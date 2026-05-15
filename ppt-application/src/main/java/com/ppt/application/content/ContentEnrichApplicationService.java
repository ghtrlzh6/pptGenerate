package com.ppt.application.content;

import com.ppt.application.job.SseEmitterRegistry;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.EnrichedContent;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.model.RetrievedChunk;
import com.ppt.domain.port.AsyncJobPort;
import com.ppt.domain.port.ContentCondensationPort;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.port.PageContentRepository;
import com.ppt.domain.port.RetrievalLogPort;
import com.ppt.domain.port.RetrievalPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 应用服务：RAG 内容补全（Session 4.5）
 *
 * <p>流程：
 * <ol>
 *   <li>遍历项目所有 PENDING 页面</li>
 *   <li>每页用 {@link CompletableFuture} 并行执行：SINGLE_QUERY 检索 → 内容浓缩 → 持久化</li>
 *   <li>更新 async_job 进度，SSE 推送 CONTENT_PROGRESS 事件</li>
 * </ol>
 */
@Service
public class ContentEnrichApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ContentEnrichApplicationService.class);

    private static final int TOP_K = 5;
    private static final float SIMILARITY_THRESHOLD = 0.0f;
    private static final String DEFAULT_MODEL = "deepseek-chat";
    private static final String RETRIEVAL_STRATEGY = "SINGLE_QUERY";

    private final OutlineProjectRepository projectRepository;
    private final RetrievalPort retrievalPort;
    private final ContentCondensationPort condensationPort;
    private final PageContentRepository pageContentRepository;
    private final RetrievalLogPort retrievalLogPort;
    private final AsyncJobPort asyncJobPort;
    private final SseEmitterRegistry sseRegistry;

    public ContentEnrichApplicationService(OutlineProjectRepository projectRepository,
                                            RetrievalPort retrievalPort,
                                            ContentCondensationPort condensationPort,
                                            PageContentRepository pageContentRepository,
                                            RetrievalLogPort retrievalLogPort,
                                            AsyncJobPort asyncJobPort,
                                            SseEmitterRegistry sseRegistry) {
        this.projectRepository = projectRepository;
        this.retrievalPort = retrievalPort;
        this.condensationPort = condensationPort;
        this.pageContentRepository = pageContentRepository;
        this.retrievalLogPort = retrievalLogPort;
        this.asyncJobPort = asyncJobPort;
        this.sseRegistry = sseRegistry;
    }

    // ----------------------------------------------------------------
    // 触发内容补全（立即返回 jobId，异步执行）
    // ----------------------------------------------------------------

    public String triggerEnrich(String projectId, String modelId) {
        // Verify project exists
        OutlineProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        String jobId = UUID.randomUUID().toString();
        asyncJobPort.createJob(jobId, "CONTENT_ENRICH", projectId);
        projectRepository.updateStatus(projectId, OutlineProject.ProjectStatus.CONTENT_ENRICHING);

        String effectiveModel = (modelId != null && !modelId.isBlank()) ? modelId : DEFAULT_MODEL;
        String targetAudience = project.getTargetAudience();

        executeEnrichAsync(jobId, projectId, targetAudience, effectiveModel);
        return jobId;
    }

    // ----------------------------------------------------------------
    // 异步执行（虚拟线程池）
    // ----------------------------------------------------------------

    @Async
    public void executeEnrichAsync(String jobId, String projectId,
                                    String targetAudience, String modelId) {
        try {
            asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.RUNNING);

            // Load PENDING pages
            List<OutlinePage> pendingPages = projectRepository.findPagesByProjectId(projectId)
                    .stream()
                    .filter(p -> p.getContentStatus() == OutlinePage.ContentStatus.PENDING
                              || p.getContentStatus() == OutlinePage.ContentStatus.FAILED)
                    .collect(Collectors.toList());

            if (pendingPages.isEmpty()) {
                log.info("[ContentEnrich] No pending pages for projectId={}", projectId);
                asyncJobPort.updateProgress(jobId, 100, "无待补全页面");
                asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.COMPLETED);
                sseRegistry.sendDone(jobId, projectId);
                return;
            }

            int total = pendingPages.size();
            AtomicInteger completed = new AtomicInteger(0);

            sseRegistry.sendProgress(jobId, 5, "开始补全 " + total + " 页内容...", "CONTENT_PROGRESS");
            asyncJobPort.updateProgress(jobId, 5, "开始补全 " + total + " 页");

            // Process each page in parallel using CompletableFuture
            List<CompletableFuture<Void>> futures = pendingPages.stream()
                    .map(page -> CompletableFuture.runAsync(() ->
                            enrichPage(page, projectId, targetAudience, modelId, jobId, total, completed)))
                    .collect(Collectors.toList());

            // Wait for all pages to complete
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

            // Update project status
            projectRepository.updateStatus(projectId, OutlineProject.ProjectStatus.CONTENT_DONE);
            asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.COMPLETED);
            asyncJobPort.updateProgress(jobId, 100, "内容补全完成，共 " + total + " 页");
            sseRegistry.sendDone(jobId, projectId);

            log.info("[ContentEnrich] Done: projectId={}, jobId={}, pages={}", projectId, jobId, total);

        } catch (Exception e) {
            log.error("[ContentEnrich] Failed: projectId={}, jobId={}", projectId, jobId, e);
            asyncJobPort.markFailed(jobId, e.getMessage(), null);
            projectRepository.updateStatus(projectId, OutlineProject.ProjectStatus.FAILED);
            sseRegistry.sendError(jobId, 50002, e.getMessage() != null ? e.getMessage() : "内容补全失败");
        }
    }

    // ----------------------------------------------------------------
    // Private: enrich a single page
    // ----------------------------------------------------------------

    private void enrichPage(OutlinePage page, String projectId, String targetAudience,
                             String modelId, String jobId, int total, AtomicInteger completed) {
        String pageId = page.getPageId();
        log.debug("[ContentEnrich] Processing pageId={} headline='{}'", pageId, page.getHeadline());
        try {
            // Mark as RETRIEVING
            projectRepository.updatePageContentStatus(pageId, OutlinePage.ContentStatus.RETRIEVING);

            // Step 1: SINGLE_QUERY retrieval
            long retrievalStart = System.currentTimeMillis();
            List<RetrievedChunk> chunks = retrievalPort.retrieveSingleQuery(
                    page.getHeadline(), TOP_K, SIMILARITY_THRESHOLD);
            long retrievalMs = System.currentTimeMillis() - retrievalStart;

            // Step 2: Log retrieval
            retrievalLogPort.log(projectId, pageId, RETRIEVAL_STRATEGY,
                    page.getHeadline(), chunks, TOP_K, SIMILARITY_THRESHOLD, retrievalMs);

            // Step 3: Condense content
            EnrichedContent enriched = condensationPort.condense(page, chunks, targetAudience, modelId);

            // Step 4: Persist
            pageContentRepository.saveOrUpdate(pageId, projectId, enriched,
                    List.of(page.getHeadline()), modelId, RETRIEVAL_STRATEGY);

            // Mark as ENRICHED
            projectRepository.updatePageContentStatus(pageId, OutlinePage.ContentStatus.ENRICHED);

        } catch (Exception e) {
            log.error("[ContentEnrich] Page failed: pageId={}: {}", pageId, e.getMessage(), e);
            try {
                projectRepository.updatePageContentStatus(pageId, OutlinePage.ContentStatus.FAILED);
            } catch (Exception ignore) { /* best effort */ }
        } finally {
            int done = completed.incrementAndGet();
            int progress = 5 + (int) ((double) done / total * 90);
            String msg = String.format("已完成 %d/%d 页", done, total);
            asyncJobPort.updateProgress(jobId, progress, msg);
            sseRegistry.sendProgress(jobId, progress, msg, "CONTENT_PROGRESS");
        }
    }

    // ----------------------------------------------------------------
    // Query job status
    // ----------------------------------------------------------------

    public Map<String, Object> getEnrichStatus(String jobId) {
        Map<String, Object> progress = asyncJobPort.getProgress(jobId);
        if (progress == null) {
            throw new BusinessException(ErrorCode.JOB_NOT_FOUND, "任务不存在: " + jobId);
        }
        return progress;
    }
}

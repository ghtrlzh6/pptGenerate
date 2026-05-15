package com.ppt.api.controller;

import com.ppt.api.dto.response.ApiResponse;
import com.ppt.application.content.ContentEnrichApplicationService;
import com.ppt.application.job.SseEmitterRegistry;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.EnrichedContent;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.port.AsyncJobPort;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.port.PageContentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller：RAG 内容补全 API（Session 4.5）
 * Base path: /api/v1/content
 */
@RestController
@RequestMapping("/api/v1/content")
public class ContentController {

    private static final Logger log = LoggerFactory.getLogger(ContentController.class);

    private final ContentEnrichApplicationService enrichService;
    private final SseEmitterRegistry sseRegistry;
    private final OutlineProjectRepository projectRepository;
    private final PageContentRepository pageContentRepository;
    private final AsyncJobPort asyncJobPort;

    public ContentController(ContentEnrichApplicationService enrichService,
                              SseEmitterRegistry sseRegistry,
                              OutlineProjectRepository projectRepository,
                              PageContentRepository pageContentRepository,
                              AsyncJobPort asyncJobPort) {
        this.enrichService = enrichService;
        this.sseRegistry = sseRegistry;
        this.projectRepository = projectRepository;
        this.pageContentRepository = pageContentRepository;
        this.asyncJobPort = asyncJobPort;
    }

    // ----------------------------------------------------------------
    // POST /content/enrich — 触发内容补全
    // ----------------------------------------------------------------

    /**
     * 触发指定项目的 RAG 内容补全任务。
     * 立即返回 jobId，通过 SSE 订阅实时进度。
     *
     * @param body 请求体：{ "projectId": "...", "modelId": "deepseek-chat" }
     */
    @PostMapping("/enrich")
    public ApiResponse<Map<String, Object>> triggerEnrich(@RequestBody Map<String, Object> body) {
        String projectId = (String) body.get("projectId");
        if (projectId == null || projectId.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "projectId 不能为空");
        }
        String modelId = (String) body.getOrDefault("modelId", null);

        String jobId = enrichService.triggerEnrich(projectId, modelId);

        Map<String, Object> result = new HashMap<>();
        result.put("jobId", jobId);
        result.put("projectId", projectId);
        result.put("status", "QUEUED");
        result.put("message", "内容补全任务已提交，请订阅 SSE 获取进度");
        return ApiResponse.ok(result);
    }

    // ----------------------------------------------------------------
    // GET /content/enrich/status?jobId=... — 查询补全任务状态
    // ----------------------------------------------------------------

    @GetMapping("/enrich/status")
    public ApiResponse<Map<String, Object>> getEnrichStatus(@RequestParam("jobId") String jobId) {
        Map<String, Object> status = enrichService.getEnrichStatus(jobId);
        return ApiResponse.ok(status);
    }

    // ----------------------------------------------------------------
    // GET /content/enrich/stream?jobId=... — SSE 进度订阅
    // ----------------------------------------------------------------

    @GetMapping(value = "/enrich/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEnrich(@RequestParam("jobId") String jobId) {
        log.info("[ContentController] SSE stream requested for jobId={}", jobId);
        SseEmitter emitter = sseRegistry.create(jobId);

        // Race-condition guard: if the async job finished before the client subscribed,
        // the DONE/ERROR events were sent to a non-existent emitter and got lost.
        // Check status now that the emitter is registered and replay the final event.
        try {
            Map<String, Object> progress = asyncJobPort.getProgress(jobId);
            if (progress != null) {
                String status = String.valueOf(progress.get("status"));
                if ("COMPLETED".equals(status)) {
                    sseRegistry.sendDone(jobId, jobId);
                } else if ("FAILED".equals(status)) {
                    String msg = progress.get("message") != null ? String.valueOf(progress.get("message")) : "内容补全失败";
                    sseRegistry.sendError(jobId, 500, msg);
                }
            }
        } catch (Exception e) {
            log.warn("[ContentController] Could not check job status for jobId={}: {}", jobId, e.getMessage());
        }

        return emitter;
    }

    // ----------------------------------------------------------------
    // PUT /content/pages/{pageId}/content — 手动更新页面扩写内容
    // ----------------------------------------------------------------

    /**
     * 手动更新单个页面的扩写内容（允许用户手动编辑）。
     * 请求体：{ "enrichedText": "...", "projectId": "..." }
     */
    @PutMapping("/pages/{pageId}/content")
    public ApiResponse<Void> updatePageContent(@PathVariable("pageId") String pageId,
                                                @RequestBody Map<String, Object> body) {
        String projectId = (String) body.get("projectId");
        String enrichedText = (String) body.get("enrichedText");
        if (projectId == null || projectId.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "projectId 不能为空");
        }
        if (enrichedText == null || enrichedText.isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "enrichedText 不能为空");
        }

        // Verify the page exists in the project
        List<OutlinePage> pages = projectRepository.findPagesByProjectId(projectId);
        boolean found = pages.stream().anyMatch(p -> p.getPageId().equals(pageId));
        if (!found) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "页面不存在: " + pageId);
        }

        EnrichedContent content = new EnrichedContent();
        content.setEnrichedText(enrichedText);

        pageContentRepository.saveOrUpdate(pageId, projectId, content,
                Collections.emptyList(), "manual", "MANUAL");

        projectRepository.updatePageContentStatus(pageId, OutlinePage.ContentStatus.ENRICHED);

        return ApiResponse.ok(null);
    }
}

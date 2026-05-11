package com.ppt.application.outline;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ppt.application.job.SseEmitterRegistry;
import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.enums.SourceType;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.GeneratedOutline;
import com.ppt.domain.model.OutlineChapter;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.port.AsyncJobPort;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.service.OutlineGenerationDomainService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 应用服务：大纲生成。
 *
 * <p>职责：
 * <ul>
 *   <li>{@link #createProject} — 创建项目，持久化 ppt_project</li>
 *   <li>{@link #triggerGenerate} — 创建 async_job，通过虚拟线程异步执行大纲生成流程</li>
 *   <li>执行过程中通过 {@link SseEmitterRegistry} 推送 SSE 进度事件</li>
 * </ul>
 */
@Service
public class OutlineApplicationService {

    private static final Logger log = LoggerFactory.getLogger(OutlineApplicationService.class);

    private final OutlineProjectRepository projectRepository;
    private final OutlineGenerationDomainService domainService;
    private final AsyncJobPort asyncJobPort;
    private final SseEmitterRegistry sseRegistry;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OutlineApplicationService(OutlineProjectRepository projectRepository,
                                     OutlineGenerationDomainService domainService,
                                     AsyncJobPort asyncJobPort,
                                     SseEmitterRegistry sseRegistry) {
        this.projectRepository = projectRepository;
        this.domainService = domainService;
        this.asyncJobPort = asyncJobPort;
        this.sseRegistry = sseRegistry;
    }

    // ----------------------------------------------------------------
    // 创建项目
    // ----------------------------------------------------------------

    /**
     * 创建新项目并持久化。
     *
     * @param title           项目标题
     * @param sourceType      输入类型（TOPIC / DOCUMENT）
     * @param sourceText      主题描述或文档内容
     * @param targetPageCount 期望页数（默认 15）
     * @param targetAudience  目标受众
     * @param language        语言（ZH / EN）
     * @param strategy        Prompt 策略
     * @param provider        LLM 提供商
     * @param modelId         模型版本
     * @param temperature     采样温度
     * @return 新建项目聚合根
     */
    public OutlineProject createProject(String title,
                                        SourceType sourceType,
                                        String sourceText,
                                        int targetPageCount,
                                        String targetAudience,
                                        String language,
                                        PromptStrategy strategy,
                                        ModelProvider provider,
                                        String modelId,
                                        double temperature) {
        String projectId = UUID.randomUUID().toString();
        OutlineProject project = OutlineProject.createTopicProject(
                projectId, title, sourceText, strategy, provider, modelId);
        project.setSourceType(sourceType);
        project.setTargetPageCount(targetPageCount > 0 ? targetPageCount : 15);
        project.setTargetAudience(targetAudience);
        project.setLanguage(language != null ? language : "ZH");
        project.setModelTemperature(BigDecimal.valueOf(temperature > 0 ? temperature : 0.7));
        projectRepository.save(project);
        log.info("[OutlineApp] Project created: projectId={}", projectId);
        return project;
    }

    // ----------------------------------------------------------------
    // 触发大纲生成
    // ----------------------------------------------------------------

    /**
     * 触发大纲生成：创建 async_job，立即返回 jobId，异步执行生成流程。
     *
     * @param projectId       项目 UUID
     * @param strategy        Prompt 策略（覆盖项目默认值，可为 null）
     * @param provider        LLM 提供商（覆盖，可为 null）
     * @param modelId         模型版本（覆盖，可为 null）
     * @param targetPageCount 期望页数（覆盖，≤0 时使用项目默认值）
     * @param targetAudience  目标受众（覆盖，可为 null）
     * @return 创建的 jobId
     */
    public String triggerGenerate(String projectId,
                                  PromptStrategy strategy,
                                  ModelProvider provider,
                                  String modelId,
                                  int targetPageCount,
                                  String targetAudience) {
        OutlineProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        // 覆盖项目参数
        PromptStrategy effectiveStrategy = strategy != null ? strategy : project.getPromptStrategy();
        ModelProvider effectiveProvider = provider != null ? provider : project.getModelProvider();
        String effectiveModelId = modelId != null ? modelId : project.getModelId();
        int effectivePageCount = targetPageCount > 0 ? targetPageCount : project.getTargetPageCount();
        String effectiveAudience = targetAudience != null ? targetAudience : project.getTargetAudience();

        String jobId = UUID.randomUUID().toString();
        asyncJobPort.createJob(jobId, "OUTLINE_GENERATE", projectId);

        // 更新项目状态
        projectRepository.updateStatus(projectId, OutlineProject.ProjectStatus.OUTLINE_GENERATING);

        // 异步执行
        executeGenerationAsync(jobId, projectId,
                project.getSourceText(), effectiveAudience, effectivePageCount,
                effectiveStrategy, effectiveProvider, effectiveModelId,
                project.getModelTemperature() != null ? project.getModelTemperature().doubleValue() : 0.7);

        return jobId;
    }

    // ----------------------------------------------------------------
    // 异步执行（虚拟线程）
    // ----------------------------------------------------------------

    @Async
    public void executeGenerationAsync(String jobId,
                                       String projectId,
                                       String sourceText,
                                       String targetAudience,
                                       int targetPageCount,
                                       PromptStrategy strategy,
                                       ModelProvider provider,
                                       String modelId,
                                       double temperature) {
        try {
            asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.RUNNING);

            // 阶段 1 — GENERATING
            sseRegistry.sendProgress(jobId, 10, "正在调用 LLM 生成大纲...", "GENERATING");
            asyncJobPort.updateProgress(jobId, 10, "正在调用 LLM 生成大纲...");

            GeneratedOutline outline = domainService.generateOutline(
                    projectId, sourceText, targetAudience, targetPageCount,
                    strategy, provider, modelId, temperature, 0.9);

            // 阶段 2 — VALIDATING（已在 DomainService 内完成，这里推送进度）
            sseRegistry.sendProgress(jobId, 60, "JSON Schema 校验通过，正在构建大纲结构...", "VALIDATING");
            asyncJobPort.updateProgress(jobId, 60, "JSON Schema 校验通过");

            // 阶段 3 — PERSISTING
            sseRegistry.sendProgress(jobId, 80, "正在持久化大纲数据...", "PERSISTING");
            asyncJobPort.updateProgress(jobId, 80, "正在持久化大纲数据...");

            OutlineProject project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

            // 将 GeneratedOutline 转为领域章节/页面并保存
            List<OutlineChapter> chapters = convertToChapters(outline, projectId);
            project.setChapters(chapters);
            project.setStatus(OutlineProject.ProjectStatus.OUTLINE_DONE);
            projectRepository.save(project);

            asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.COMPLETED);
            asyncJobPort.updateProgress(jobId, 100, "大纲生成完成");

            // 阶段 4 — DONE
            sseRegistry.sendDone(jobId, projectId);
            log.info("[OutlineApp] Generation done: projectId={}, jobId={}", projectId, jobId);

        } catch (Exception e) {
            log.error("[OutlineApp] Generation failed: projectId={}, jobId={}", projectId, jobId, e);
            asyncJobPort.markFailed(jobId, e.getMessage(), null);
            projectRepository.updateStatus(projectId, OutlineProject.ProjectStatus.FAILED);
            sseRegistry.sendError(jobId, 50001, e.getMessage() != null ? e.getMessage() : "LLM 生成失败");
        }
    }

    // ----------------------------------------------------------------
    // 私有辅助：GeneratedOutline → OutlineChapter/Page
    // ----------------------------------------------------------------

    private List<OutlineChapter> convertToChapters(GeneratedOutline outline, String projectId) {
        List<OutlineChapter> chapters = new ArrayList<>();
        if (outline.getChapters() == null) return chapters;

        for (GeneratedOutline.GeneratedChapter gc : outline.getChapters()) {
            String chapterId = UUID.randomUUID().toString();
            OutlineChapter chapter = OutlineChapter.of(
                    chapterId, projectId, gc.getChapterOrder(), gc.getTitle());
            chapter.setSpeakerNotes(gc.getSpeakerNotes());

            if (gc.getPages() != null) {
                for (GeneratedOutline.GeneratedPage gp : gc.getPages()) {
                    String pageId = UUID.randomUUID().toString();
                    OutlinePage page = OutlinePage.of(
                            pageId, chapterId, projectId,
                            gp.getPageOrder(), gp.getHeadline(), gp.getKeyPoints());
                    chapter.addPage(page);
                }
            }
            chapters.add(chapter);
        }
        return chapters;
    }

    // ----------------------------------------------------------------
    // 从对比结果应用大纲
    // ----------------------------------------------------------------

    /**
     * 将对比结果中某个 variant 的 outlineJson 作为项目主版本保存。
     *
     * @param projectId   项目 ID
     * @param outlineJson 目标 variant 的 outlineJson 字符串
     */
    public void applyComparisonResult(String projectId, String outlineJson) {
        try {
            GeneratedOutline generatedOutline = objectMapper.readValue(outlineJson, GeneratedOutline.class);
            OutlineProject project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
            List<OutlineChapter> chapters = convertToChapters(generatedOutline, projectId);
            project.setChapters(chapters);
            project.setStatus(OutlineProject.ProjectStatus.OUTLINE_DONE);
            projectRepository.save(project);
            log.info("[OutlineApp] Applied comparison result to project: projectId={}", projectId);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("[OutlineApp] Failed to apply comparison result: projectId={}", projectId, e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "应用对比结果失败：" + e.getMessage());
        }
    }
}

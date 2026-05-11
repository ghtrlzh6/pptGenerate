package com.ppt.application.outline;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.GeneratedOutline;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.port.AsyncJobPort;
import com.ppt.domain.port.ModelComparisonPort;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.service.OutlineGenerationDomainService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * 应用服务：多模型/多策略大纲并行对比。
 *
 * <p>职责：
 * <ul>
 *   <li>接收 variants 列表，使用 {@link CompletableFuture} 并行触发 N 个大纲生成任务</li>
 *   <li>聚合所有变体的大纲结果，序列化后存入 {@code model_comparison} 表</li>
 *   <li>每个变体使用独立 async_job，通过 SSE 推送进度</li>
 * </ul>
 */
@Service
public class OutlineCompareService {

    private static final Logger log = LoggerFactory.getLogger(OutlineCompareService.class);

    private final OutlineProjectRepository projectRepository;
    private final OutlineGenerationDomainService domainService;
    private final AsyncJobPort asyncJobPort;
    private final ModelComparisonPort modelComparisonPort;
    private final ObjectMapper objectMapper;

    public OutlineCompareService(OutlineProjectRepository projectRepository,
                                 OutlineGenerationDomainService domainService,
                                 AsyncJobPort asyncJobPort,
                                 ModelComparisonPort modelComparisonPort) {
        this.projectRepository = projectRepository;
        this.domainService = domainService;
        this.asyncJobPort = asyncJobPort;
        this.modelComparisonPort = modelComparisonPort;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 触发多变体对比：异步并行生成所有变体，最终聚合写入 model_comparison 表。
     *
     * @param projectId  项目 UUID
     * @param variants   变体列表，每项含 modelProvider / modelId / promptStrategy
     * @return comparisionId 和各变体的 jobId 列表
     */
    public CompareResult triggerCompare(String projectId,
                                        List<VariantRequest> variants) {
        OutlineProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        String comparisonId = UUID.randomUUID().toString();

        // 为每个变体创建 async_job
        List<String> jobIds = new ArrayList<>();
        for (VariantRequest variant : variants) {
            String jobId = UUID.randomUUID().toString();
            asyncJobPort.createJob(jobId, "COMPARE", projectId);
            jobIds.add(jobId);
        }

        // 异步并行执行
        executeCompareAsync(comparisonId, projectId, project, variants, jobIds);

        return new CompareResult(comparisonId, variants.size(), jobIds);
    }

    @Async
    public void executeCompareAsync(String comparisonId,
                                    String projectId,
                                    OutlineProject project,
                                    List<VariantRequest> variants,
                                    List<String> jobIds) {
        List<CompletableFuture<VariantResult>> futures = new ArrayList<>();

        for (int i = 0; i < variants.size(); i++) {
            final VariantRequest variant = variants.get(i);
            final String jobId = jobIds.get(i);

            CompletableFuture<VariantResult> future = CompletableFuture.supplyAsync(() -> {
                try {
                    asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.RUNNING);

                    ModelProvider provider = ModelProvider.valueOf(variant.getModelProvider().toUpperCase());
                    PromptStrategy strategy = PromptStrategy.valueOf(variant.getPromptStrategy().toUpperCase());
                    String modelId = variant.getModelId();
                    double temperature = project.getModelTemperature() != null
                            ? project.getModelTemperature().doubleValue() : 0.7;

                    long start = System.currentTimeMillis();
                    GeneratedOutline outline = domainService.generateOutline(
                            projectId,
                            project.getSourceText(),
                            project.getTargetAudience() != null ? project.getTargetAudience() : "",
                            project.getTargetPageCount(),
                            strategy,
                            provider,
                            modelId,
                            temperature,
                            0.9);
                    long durationMs = System.currentTimeMillis() - start;

                    asyncJobPort.updateJobStatus(jobId, AsyncJobPort.JobStatus.COMPLETED);
                    asyncJobPort.updateProgress(jobId, 100, "变体生成完成");

                    String outlineJson = objectMapper.writeValueAsString(outline);
                    return new VariantResult(variant, outlineJson, durationMs, null);

                } catch (Exception e) {
                    log.error("[OutlineCompare] variant failed: provider={}, strategy={}, jobId={}",
                            variant.getModelProvider(), variant.getPromptStrategy(), jobId, e);
                    asyncJobPort.markFailed(jobId, e.getMessage(), null);
                    return new VariantResult(variant, null, -1L, e.getMessage());
                }
            });

            futures.add(future);
        }

        // 等待所有变体完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // 聚合结果
        List<Map<String, Object>> variantData = new ArrayList<>();
        for (int i = 0; i < futures.size(); i++) {
            VariantResult result;
            try {
                result = futures.get(i).get();
            } catch (Exception e) {
                log.error("[OutlineCompare] future.get() failed", e);
                continue;
            }

            Map<String, Object> entry = new HashMap<>();
            entry.put("modelProvider", result.variant.getModelProvider());
            entry.put("modelId", result.variant.getModelId());
            entry.put("strategy", result.variant.getPromptStrategy());
            entry.put("outlineJson", result.outlineJson);
            entry.put("durationMs", result.durationMs);
            if (result.errorMessage != null) {
                entry.put("error", result.errorMessage);
            }
            variantData.add(entry);
        }

        // 写入 model_comparison 表
        try {
            modelComparisonPort.saveComparison(comparisonId, projectId, "OUTLINE_MODEL", variantData);
        } catch (Exception e) {
            log.error("[OutlineCompare] failed to save comparison result", e);
        }
    }

    // ----------------------------------------------------------------
    // 内部 DTO
    // ----------------------------------------------------------------

    public static class VariantRequest {
        private String modelProvider;
        private String modelId;
        private String promptStrategy;

        public VariantRequest() {}

        public VariantRequest(String modelProvider, String modelId, String promptStrategy) {
            this.modelProvider = modelProvider;
            this.modelId = modelId;
            this.promptStrategy = promptStrategy;
        }

        public String getModelProvider() { return modelProvider; }
        public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

        public String getModelId() { return modelId; }
        public void setModelId(String modelId) { this.modelId = modelId; }

        public String getPromptStrategy() { return promptStrategy; }
        public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }
    }

    public static class CompareResult {
        private final String comparisonId;
        private final int totalVariants;
        private final List<String> jobIds;

        public CompareResult(String comparisonId, int totalVariants, List<String> jobIds) {
            this.comparisonId = comparisonId;
            this.totalVariants = totalVariants;
            this.jobIds = jobIds;
        }

        public String getComparisonId() { return comparisonId; }
        public int getTotalVariants() { return totalVariants; }
        public List<String> getJobIds() { return jobIds; }
    }

    private static class VariantResult {
        final VariantRequest variant;
        final String outlineJson;
        final Long durationMs;
        final String errorMessage;

        VariantResult(VariantRequest variant, String outlineJson, Long durationMs, String errorMessage) {
            this.variant = variant;
            this.outlineJson = outlineJson;
            this.durationMs = durationMs;
            this.errorMessage = errorMessage;
        }
    }
}

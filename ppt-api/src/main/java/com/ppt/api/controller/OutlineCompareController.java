package com.ppt.api.controller;

import com.ppt.api.dto.response.ApiResponse;
import com.ppt.application.outline.OutlineApplicationService;
import com.ppt.application.outline.OutlineCompareService;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.port.ModelComparisonPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST Controller：多模型/多策略并行大纲对比 API
 * Base path: /api/v1/outlines
 */
@RestController
@RequestMapping("/api/v1/outlines")
public class OutlineCompareController {

    private final OutlineCompareService outlineCompareService;
    private final ModelComparisonPort modelComparisonPort;
    private final OutlineApplicationService outlineApplicationService;

    public OutlineCompareController(OutlineCompareService outlineCompareService,
                                    ModelComparisonPort modelComparisonPort,
                                    OutlineApplicationService outlineApplicationService) {
        this.outlineCompareService = outlineCompareService;
        this.modelComparisonPort = modelComparisonPort;
        this.outlineApplicationService = outlineApplicationService;
    }

    /**
     * POST /api/v1/outlines/compare
     * 接收 variants 列表，并行触发多个大纲生成任务。
     */
    @PostMapping("/compare")
    public ResponseEntity<ApiResponse<Map<String, Object>>> compare(
            @RequestBody CompareRequest req) {

        if (req.getProjectId() == null || req.getVariants() == null || req.getVariants().isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "projectId 和 variants 不能为空");
        }

        List<OutlineCompareService.VariantRequest> variantRequests = req.getVariants().stream()
                .map(v -> new OutlineCompareService.VariantRequest(
                        v.getModelProvider(), v.getModelId(), v.getPromptStrategy()))
                .collect(Collectors.toList());

        OutlineCompareService.CompareResult result =
                outlineCompareService.triggerCompare(req.getProjectId(), variantRequests);

        return ResponseEntity.status(202).body(ApiResponse.ok(Map.of(
                "comparisonId", result.getComparisonId(),
                "totalVariants", result.getTotalVariants(),
                "jobIds", result.getJobIds()
        )));
    }

    /**
     * GET /api/v1/outlines/comparisons/{comparisonId}
     * 查询对比结果，若后台还在生成中返回 202，完成后返回 200 + 详细数据。
     */
    @GetMapping("/comparisons/{comparisonId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getComparison(
            @PathVariable("comparisonId") String comparisonId) {

        return modelComparisonPort.findByComparisonId(comparisonId)
                .map(data -> ResponseEntity.ok(ApiResponse.ok(data)))
                .orElse(ResponseEntity.status(202).body(ApiResponse.ok(Map.of(
                        "status", "PENDING",
                        "comparisonId", comparisonId
                ))));
    }

    /**
     * POST /api/v1/outlines/comparisons/{comparisonId}/apply
     * 将对比结果中指定 variant 的大纲设为项目主版本。
     */
    @PostMapping("/comparisons/{comparisonId}/apply")
    public ResponseEntity<ApiResponse<Map<String, Object>>> applyComparison(
            @PathVariable("comparisonId") String comparisonId,
            @RequestBody ApplyRequest req) {

        if (req.getModelId() == null || req.getModelId().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "modelId 不能为空");
        }

        Map<String, Object> comparisonData = modelComparisonPort.findByComparisonId(comparisonId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "对比记录不存在或尚未完成"));

        String projectId = (String) comparisonData.get("projectId");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> variants = (List<Map<String, Object>>) comparisonData.get("variants");
        if (variants == null || variants.isEmpty()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "对比记录中无 variant 数据");
        }

        Map<String, Object> chosen = variants.stream()
                .filter(v -> req.getModelId().equals(v.get("modelId")))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "未找到 modelId=" + req.getModelId() + " 的 variant"));

        String outlineJson = (String) chosen.get("outlineJson");
        if (outlineJson == null || outlineJson.isBlank()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "该 variant 无有效大纲数据");
        }

        outlineApplicationService.applyComparisonResult(projectId, outlineJson);
        modelComparisonPort.updateWinner(comparisonId, req.getModelId());

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "projectId", projectId,
                "appliedModelId", req.getModelId()
        )));
    }

    // ----------------------------------------------------------------
    // Request DTOs
    // ----------------------------------------------------------------

    public static class ApplyRequest {
        private String modelId;

        public String getModelId() { return modelId; }
        public void setModelId(String modelId) { this.modelId = modelId; }
    }

    public static class CompareRequest {
        private String projectId;
        private List<VariantDto> variants;

        public String getProjectId() { return projectId; }
        public void setProjectId(String projectId) { this.projectId = projectId; }

        public List<VariantDto> getVariants() { return variants; }
        public void setVariants(List<VariantDto> variants) { this.variants = variants; }
    }

    public static class VariantDto {
        private String modelProvider;
        private String modelId;
        private String promptStrategy;

        public String getModelProvider() { return modelProvider; }
        public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

        public String getModelId() { return modelId; }
        public void setModelId(String modelId) { this.modelId = modelId; }

        public String getPromptStrategy() { return promptStrategy; }
        public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }
    }
}

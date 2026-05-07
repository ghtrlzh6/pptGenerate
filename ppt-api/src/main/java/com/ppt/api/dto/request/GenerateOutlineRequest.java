package com.ppt.api.dto.request;

/**
 * 触发大纲生成请求 DTO
 * 所有字段均可覆盖项目默认配置；不传则使用项目默认值。
 */
public class GenerateOutlineRequest {

    private String promptStrategy;    // COT | FEW_SHOT | COT_FEW_SHOT
    private String modelProvider;     // DEEPSEEK | QWEN | GLM
    private String modelId;
    private Integer targetPageCount;
    private String targetAudience;

    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }
    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }
    public String getModelId() { return modelId; }
    public void setModelId(String modelId) { this.modelId = modelId; }
    public Integer getTargetPageCount() { return targetPageCount; }
    public void setTargetPageCount(Integer targetPageCount) { this.targetPageCount = targetPageCount; }
    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }
}

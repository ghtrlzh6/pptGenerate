package com.ppt.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 创建项目请求 DTO
 */
public class CreateProjectRequest {

    @NotBlank(message = "title must not be blank")
    @Size(max = 255, message = "title must not exceed 255 characters")
    private String title;

    @NotBlank(message = "sourceType must not be blank")
    private String sourceType;  // TOPIC | DOCUMENT

    @NotBlank(message = "sourceText must not be blank")
    private String sourceText;

    private Integer targetPageCount;
    private String targetAudience;
    private String language;
    private String promptStrategy;  // COT | FEW_SHOT | COT_FEW_SHOT

    @Valid
    @NotNull(message = "modelConfig must not be null")
    private ModelConfigDto modelConfig;

    public static class ModelConfigDto {
        @NotBlank(message = "modelConfig.provider must not be blank")
        private String provider;
        @NotBlank(message = "modelConfig.modelId must not be blank")
        private String modelId;
        private Double temperature;
        private Integer maxTokens;

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getModelId() { return modelId; }
        public void setModelId(String modelId) { this.modelId = modelId; }
        public Double getTemperature() { return temperature; }
        public void setTemperature(Double temperature) { this.temperature = temperature; }
        public Integer getMaxTokens() { return maxTokens; }
        public void setMaxTokens(Integer maxTokens) { this.maxTokens = maxTokens; }
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getSourceText() { return sourceText; }
    public void setSourceText(String sourceText) { this.sourceText = sourceText; }
    public Integer getTargetPageCount() { return targetPageCount; }
    public void setTargetPageCount(Integer targetPageCount) { this.targetPageCount = targetPageCount; }
    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }
    public ModelConfigDto getModelConfig() { return modelConfig; }
    public void setModelConfig(ModelConfigDto modelConfig) { this.modelConfig = modelConfig; }
}

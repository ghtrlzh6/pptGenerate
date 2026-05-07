package com.ppt.api.dto.response;

import java.time.LocalDateTime;

/**
 * 项目详情响应 DTO
 */
public class ProjectDetailResponse {

    private String projectId;
    private String title;
    private String status;
    private String sourceType;
    private String sourceText;
    private Integer targetPageCount;
    private String targetAudience;
    private String language;
    private ModelConfigDto modelConfig;
    private String promptStrategy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static class ModelConfigDto {
        private String provider;
        private String modelId;
        private Double temperature;

        public String getProvider() { return provider; }
        public void setProvider(String provider) { this.provider = provider; }
        public String getModelId() { return modelId; }
        public void setModelId(String modelId) { this.modelId = modelId; }
        public Double getTemperature() { return temperature; }
        public void setTemperature(Double temperature) { this.temperature = temperature; }
    }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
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
    public ModelConfigDto getModelConfig() { return modelConfig; }
    public void setModelConfig(ModelConfigDto modelConfig) { this.modelConfig = modelConfig; }
    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

package com.ppt.api.dto.response;

import java.time.LocalDateTime;

/**
 * 项目摘要响应 DTO（用于列表查询）
 */
public class ProjectSummaryResponse {

    private String projectId;
    private String title;
    private String status;
    private String modelProvider;
    private String promptStrategy;
    private LocalDateTime createdAt;

    public static ProjectSummaryResponse of(String projectId, String title, String status,
                                            String modelProvider, String promptStrategy,
                                            LocalDateTime createdAt) {
        ProjectSummaryResponse r = new ProjectSummaryResponse();
        r.projectId = projectId;
        r.title = title;
        r.status = status;
        r.modelProvider = modelProvider;
        r.promptStrategy = promptStrategy;
        r.createdAt = createdAt;
        return r;
    }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }
    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

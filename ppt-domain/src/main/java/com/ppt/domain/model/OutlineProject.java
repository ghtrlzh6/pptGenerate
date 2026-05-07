package com.ppt.domain.model;

import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.enums.SourceType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 聚合根：PPT 大纲生成项目
 * 对应数据库表 ppt_project
 */
public class OutlineProject {

    /** 业务主键（UUID） */
    private String projectId;

    /** 项目/PPT 标题 */
    private String title;

    /** 项目描述 */
    private String description;

    /** 输入类型：TOPIC | DOCUMENT */
    private SourceType sourceType;

    /** 原始输入文本（主题短语或完整文档） */
    private String sourceText;

    /**
     * 项目状态
     * CREATED | OUTLINE_GENERATING | OUTLINE_DONE | CONTENT_ENRICHING |
     * CONTENT_DONE | EVALUATING | EVALUATED | FAILED
     */
    private ProjectStatus status;

    /** 期望生成的幻灯片总页数，默认 15 */
    private int targetPageCount;

    /** 目标受众描述 */
    private String targetAudience;

    /** 语言：ZH | EN */
    private String language;

    /** Prompt 策略 */
    private PromptStrategy promptStrategy;

    /** LLM 提供商 */
    private ModelProvider modelProvider;

    /** 具体模型版本，如 deepseek-chat */
    private String modelId;

    /** LLM temperature 参数 */
    private BigDecimal modelTemperature;

    /** LLM top_p 参数 */
    private BigDecimal modelTopP;

    /** 创建用户标识 */
    private String createdBy;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 项目下的章节列表（聚合内集合） */
    private List<OutlineChapter> chapters = new ArrayList<>();

    // ----------------------------------------------------------------
    // 枚举：项目状态
    // ----------------------------------------------------------------
    public enum ProjectStatus {
        CREATED,
        OUTLINE_GENERATING,
        OUTLINE_DONE,
        CONTENT_ENRICHING,
        CONTENT_DONE,
        EVALUATING,
        EVALUATED,
        FAILED
    }

    // ----------------------------------------------------------------
    // 工厂方法
    // ----------------------------------------------------------------

    /**
     * 创建新项目（TOPIC 来源）
     */
    public static OutlineProject createTopicProject(String projectId,
                                                     String title,
                                                     String sourceText,
                                                     PromptStrategy strategy,
                                                     ModelProvider provider,
                                                     String modelId) {
        OutlineProject project = new OutlineProject();
        project.projectId = projectId;
        project.title = title;
        project.sourceType = SourceType.TOPIC;
        project.sourceText = sourceText;
        project.status = ProjectStatus.CREATED;
        project.targetPageCount = 15;
        project.language = "ZH";
        project.promptStrategy = strategy;
        project.modelProvider = provider;
        project.modelId = modelId;
        project.modelTemperature = new BigDecimal("0.70");
        project.modelTopP = new BigDecimal("0.90");
        return project;
    }

    // ----------------------------------------------------------------
    // 业务方法
    // ----------------------------------------------------------------

    /** 标记为大纲生成中 */
    public void startOutlineGeneration() {
        this.status = ProjectStatus.OUTLINE_GENERATING;
    }

    /** 大纲生成完成，挂载章节列表 */
    public void completeOutlineGeneration(List<OutlineChapter> chapters) {
        this.chapters = new ArrayList<>(chapters);
        this.status = ProjectStatus.OUTLINE_DONE;
    }

    /** 标记为内容补全中 */
    public void startContentEnrichment() {
        this.status = ProjectStatus.CONTENT_ENRICHING;
    }

    /** 内容补全完成 */
    public void completeContentEnrichment() {
        this.status = ProjectStatus.CONTENT_DONE;
    }

    /** 标记失败 */
    public void markFailed() {
        this.status = ProjectStatus.FAILED;
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public SourceType getSourceType() { return sourceType; }
    public void setSourceType(SourceType sourceType) { this.sourceType = sourceType; }

    public String getSourceText() { return sourceText; }
    public void setSourceText(String sourceText) { this.sourceText = sourceText; }

    public ProjectStatus getStatus() { return status; }
    public void setStatus(ProjectStatus status) { this.status = status; }

    public int getTargetPageCount() { return targetPageCount; }
    public void setTargetPageCount(int targetPageCount) { this.targetPageCount = targetPageCount; }

    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public PromptStrategy getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(PromptStrategy promptStrategy) { this.promptStrategy = promptStrategy; }

    public ModelProvider getModelProvider() { return modelProvider; }
    public void setModelProvider(ModelProvider modelProvider) { this.modelProvider = modelProvider; }

    public String getModelId() { return modelId; }
    public void setModelId(String modelId) { this.modelId = modelId; }

    public BigDecimal getModelTemperature() { return modelTemperature; }
    public void setModelTemperature(BigDecimal modelTemperature) { this.modelTemperature = modelTemperature; }

    public BigDecimal getModelTopP() { return modelTopP; }
    public void setModelTopP(BigDecimal modelTopP) { this.modelTopP = modelTopP; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<OutlineChapter> getChapters() { return chapters; }
    public void setChapters(List<OutlineChapter> chapters) { this.chapters = chapters; }
}

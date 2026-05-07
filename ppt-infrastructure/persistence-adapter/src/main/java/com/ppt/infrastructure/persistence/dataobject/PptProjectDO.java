package com.ppt.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 数据对象（DO）：ppt_project 表
 */
@TableName("ppt_project")
public class PptProjectDO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("project_id")
    private String projectId;

    @TableField("title")
    private String title;

    @TableField("description")
    private String description;

    @TableField("source_type")
    private String sourceType;

    @TableField("source_text")
    private String sourceText;

    @TableField("status")
    private String status;

    @TableField("target_page_count")
    private Integer targetPageCount;

    @TableField("target_audience")
    private String targetAudience;

    @TableField("language")
    private String language;

    @TableField("prompt_strategy")
    private String promptStrategy;

    @TableField("model_provider")
    private String modelProvider;

    @TableField("model_id")
    private String modelId;

    @TableField("model_temperature")
    private BigDecimal modelTemperature;

    @TableField("model_top_p")
    private BigDecimal modelTopP;

    @TableField("created_by")
    private String createdBy;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;

    @TableField("deleted_at")
    private LocalDateTime deletedAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getSourceText() { return sourceText; }
    public void setSourceText(String sourceText) { this.sourceText = sourceText; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getTargetPageCount() { return targetPageCount; }
    public void setTargetPageCount(Integer targetPageCount) { this.targetPageCount = targetPageCount; }

    public String getTargetAudience() { return targetAudience; }
    public void setTargetAudience(String targetAudience) { this.targetAudience = targetAudience; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }

    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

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

    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}

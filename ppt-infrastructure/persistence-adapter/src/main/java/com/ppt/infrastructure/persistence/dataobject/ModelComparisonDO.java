package com.ppt.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 数据对象（DO）：model_comparison 表
 * 存储多模型/多策略大纲并行对比结果
 */
@TableName("model_comparison")
public class ModelComparisonDO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("comparison_id")
    private String comparisonId;

    @TableField("project_id")
    private String projectId;

    @TableField("comparison_type")
    private String comparisonType;

    /** JSON: [{modelProvider, modelId, strategy, outlineJson, reportId, overallScore, durationMs}] */
    @TableField("variants")
    private String variants;

    @TableField("winner")
    private String winner;

    @TableField("analyst_notes")
    private String analystNotes;

    @TableField("created_at")
    private LocalDateTime createdAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getComparisonId() { return comparisonId; }
    public void setComparisonId(String comparisonId) { this.comparisonId = comparisonId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getComparisonType() { return comparisonType; }
    public void setComparisonType(String comparisonType) { this.comparisonType = comparisonType; }

    public String getVariants() { return variants; }
    public void setVariants(String variants) { this.variants = variants; }

    public String getWinner() { return winner; }
    public void setWinner(String winner) { this.winner = winner; }

    public String getAnalystNotes() { return analystNotes; }
    public void setAnalystNotes(String analystNotes) { this.analystNotes = analystNotes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

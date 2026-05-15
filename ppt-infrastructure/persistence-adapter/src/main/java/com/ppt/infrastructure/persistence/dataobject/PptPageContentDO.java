package com.ppt.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 数据对象（DO）：ppt_page_content 表
 * 存储 RAG 内容补全结果，与 ppt_page 1:1。
 */
@TableName(value = "ppt_page_content", autoResultMap = true)
public class PptPageContentDO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("page_id")
    private String pageId;

    @TableField("project_id")
    private String projectId;

    @TableField("enriched_text")
    private String enrichedText;

    /** 格式：[{original, expanded}] */
    @TableField(value = "key_points_enriched", typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> keyPointsEnriched;

    /** 实际使用的检索查询列表 */
    @TableField(value = "retrieval_queries", typeHandler = JacksonTypeHandler.class)
    private List<String> retrievalQueries;

    /** 格式：[{index, source, chunkId, relevance}] */
    @TableField(value = "source_citations", typeHandler = JacksonTypeHandler.class)
    private List<Map<String, Object>> sourceCitations;

    @TableField("token_count")
    private Integer tokenCount;

    @TableField("condensation_model")
    private String condensationModel;

    @TableField("condensation_strategy")
    private String condensationStrategy;

    @TableField("version")
    private Integer version;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPageId() { return pageId; }
    public void setPageId(String pageId) { this.pageId = pageId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getEnrichedText() { return enrichedText; }
    public void setEnrichedText(String enrichedText) { this.enrichedText = enrichedText; }

    public List<Map<String, Object>> getKeyPointsEnriched() { return keyPointsEnriched; }
    public void setKeyPointsEnriched(List<Map<String, Object>> keyPointsEnriched) { this.keyPointsEnriched = keyPointsEnriched; }

    public List<String> getRetrievalQueries() { return retrievalQueries; }
    public void setRetrievalQueries(List<String> retrievalQueries) { this.retrievalQueries = retrievalQueries; }

    public List<Map<String, Object>> getSourceCitations() { return sourceCitations; }
    public void setSourceCitations(List<Map<String, Object>> sourceCitations) { this.sourceCitations = sourceCitations; }

    public Integer getTokenCount() { return tokenCount; }
    public void setTokenCount(Integer tokenCount) { this.tokenCount = tokenCount; }

    public String getCondensationModel() { return condensationModel; }
    public void setCondensationModel(String condensationModel) { this.condensationModel = condensationModel; }

    public String getCondensationStrategy() { return condensationStrategy; }
    public void setCondensationStrategy(String condensationStrategy) { this.condensationStrategy = condensationStrategy; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

package com.ppt.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据对象（DO）：retrieval_log 表
 * 记录每次 RAG 检索操作，支持策略 A/B 对比分析。
 */
@TableName(value = "retrieval_log", autoResultMap = true)
public class RetrievalLogDO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("log_id")
    private String logId;

    @TableField("project_id")
    private String projectId;

    @TableField("page_id")
    private String pageId;

    @TableField("retrieval_strategy")
    private String retrievalStrategy;

    @TableField("original_query")
    private String originalQuery;

    /** MULTI_QUERY / HYDE 改写后的查询列表 */
    @TableField(value = "rewritten_queries", typeHandler = JacksonTypeHandler.class)
    private List<String> rewrittenQueries;

    /** RRF 重排后实际使用的 chunk_id 列表 */
    @TableField(value = "retrieved_chunk_ids", typeHandler = JacksonTypeHandler.class)
    private List<String> retrievedChunkIds;

    @TableField("top_k")
    private Integer topK;

    @TableField("similarity_threshold")
    private java.math.BigDecimal similarityThreshold;

    @TableField("web_search_used")
    private Boolean webSearchUsed;

    @TableField("duration_ms")
    private Integer durationMs;

    @TableField("created_at")
    private LocalDateTime createdAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getLogId() { return logId; }
    public void setLogId(String logId) { this.logId = logId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getPageId() { return pageId; }
    public void setPageId(String pageId) { this.pageId = pageId; }

    public String getRetrievalStrategy() { return retrievalStrategy; }
    public void setRetrievalStrategy(String retrievalStrategy) { this.retrievalStrategy = retrievalStrategy; }

    public String getOriginalQuery() { return originalQuery; }
    public void setOriginalQuery(String originalQuery) { this.originalQuery = originalQuery; }

    public List<String> getRewrittenQueries() { return rewrittenQueries; }
    public void setRewrittenQueries(List<String> rewrittenQueries) { this.rewrittenQueries = rewrittenQueries; }

    public List<String> getRetrievedChunkIds() { return retrievedChunkIds; }
    public void setRetrievedChunkIds(List<String> retrievedChunkIds) { this.retrievedChunkIds = retrievedChunkIds; }

    public Integer getTopK() { return topK; }
    public void setTopK(Integer topK) { this.topK = topK; }

    public java.math.BigDecimal getSimilarityThreshold() { return similarityThreshold; }
    public void setSimilarityThreshold(java.math.BigDecimal similarityThreshold) { this.similarityThreshold = similarityThreshold; }

    public Boolean getWebSearchUsed() { return webSearchUsed; }
    public void setWebSearchUsed(Boolean webSearchUsed) { this.webSearchUsed = webSearchUsed; }

    public Integer getDurationMs() { return durationMs; }
    public void setDurationMs(Integer durationMs) { this.durationMs = durationMs; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

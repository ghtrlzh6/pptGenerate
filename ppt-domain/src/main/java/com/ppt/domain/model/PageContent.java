package com.ppt.domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 领域实体：PPT 页面 RAG 补全内容
 * 对应数据库表 ppt_page_content（与 ppt_page 1:1）
 * RAG 流程完成后写入
 */
public class PageContent {

    /** 关联页面 UUID */
    private String pageId;

    /** 关联项目 UUID */
    private String projectId;

    /** RAG 浓缩后的页面扩写文本（200-350字） */
    private String enrichedText;

    /**
     * 各要点扩写详情
     * 格式：[{original: "...", expanded: "..."}]
     */
    private List<KeyPointEnriched> keyPointsEnriched = new ArrayList<>();

    /** 实际使用的检索查询列表 */
    private List<String> retrievalQueries = new ArrayList<>();

    /**
     * 引用来源列表
     * 格式：[{index, source, chunkId, relevance}]
     */
    private List<SourceCitation> sourceCitations = new ArrayList<>();

    /** 补全文本的 Token 数量 */
    private int tokenCount;

    /** 执行浓缩的 LLM 模型 ID */
    private String condensationModel;

    /** 检索策略：SINGLE_QUERY | MULTI_QUERY | HYDE */
    private String condensationStrategy;

    /** 重新补全时版本号递增，默认 1 */
    private int version;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ----------------------------------------------------------------
    // 内部值对象：要点扩写
    // ----------------------------------------------------------------
    public static class KeyPointEnriched {
        /** 原始要点文本 */
        private String original;
        /** 扩写后文本 */
        private String expanded;

        public KeyPointEnriched() {}

        public KeyPointEnriched(String original, String expanded) {
            this.original = original;
            this.expanded = expanded;
        }

        public String getOriginal() { return original; }
        public void setOriginal(String original) { this.original = original; }

        public String getExpanded() { return expanded; }
        public void setExpanded(String expanded) { this.expanded = expanded; }
    }

    // ----------------------------------------------------------------
    // 内部值对象：引用来源
    // ----------------------------------------------------------------
    public static class SourceCitation {
        /** 引用序号 */
        private int index;
        /** 来源描述（文件名或 URL） */
        private String source;
        /** 关联的 chunk ID */
        private String chunkId;
        /** 相关度分数 [0,1] */
        private double relevance;

        public SourceCitation() {}

        public SourceCitation(int index, String source, String chunkId, double relevance) {
            this.index = index;
            this.source = source;
            this.chunkId = chunkId;
            this.relevance = relevance;
        }

        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public String getChunkId() { return chunkId; }
        public void setChunkId(String chunkId) { this.chunkId = chunkId; }

        public double getRelevance() { return relevance; }
        public void setRelevance(double relevance) { this.relevance = relevance; }
    }

    // ----------------------------------------------------------------
    // 工厂方法
    // ----------------------------------------------------------------

    public static PageContent create(String pageId, String projectId) {
        PageContent content = new PageContent();
        content.pageId = pageId;
        content.projectId = projectId;
        content.version = 1;
        return content;
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getPageId() { return pageId; }
    public void setPageId(String pageId) { this.pageId = pageId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getEnrichedText() { return enrichedText; }
    public void setEnrichedText(String enrichedText) { this.enrichedText = enrichedText; }

    public List<KeyPointEnriched> getKeyPointsEnriched() { return keyPointsEnriched; }
    public void setKeyPointsEnriched(List<KeyPointEnriched> keyPointsEnriched) { this.keyPointsEnriched = keyPointsEnriched; }

    public List<String> getRetrievalQueries() { return retrievalQueries; }
    public void setRetrievalQueries(List<String> retrievalQueries) { this.retrievalQueries = retrievalQueries; }

    public List<SourceCitation> getSourceCitations() { return sourceCitations; }
    public void setSourceCitations(List<SourceCitation> sourceCitations) { this.sourceCitations = sourceCitations; }

    public int getTokenCount() { return tokenCount; }
    public void setTokenCount(int tokenCount) { this.tokenCount = tokenCount; }

    public String getCondensationModel() { return condensationModel; }
    public void setCondensationModel(String condensationModel) { this.condensationModel = condensationModel; }

    public String getCondensationStrategy() { return condensationStrategy; }
    public void setCondensationStrategy(String condensationStrategy) { this.condensationStrategy = condensationStrategy; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

package com.ppt.domain.model;

import java.util.List;

/**
 * 领域值对象：RAG 内容浓缩结果（ContentCondensationService 输出）。
 * 对应 LLM 返回的 JSON 结构，持久化到 ppt_page_content 表。
 */
public class EnrichedContent {

    /** 完整扩写文本（段落形式，各要点自然衔接，200-350字） */
    private String enrichedText;

    /** 各要点扩写详情 */
    private List<KeyPointEnriched> keyPointsEnriched;

    /** 引用来源列表 */
    private List<Citation> citations;

    public EnrichedContent() {}

    // ----------------------------------------------------------------
    // 内部值对象：要点扩写
    // ----------------------------------------------------------------

    public static class KeyPointEnriched {
        /** 原始要点文本 */
        private String original;
        /** 扩写后文本（2-3句话） */
        private String expanded;

        public KeyPointEnriched() {}

        public String getOriginal() { return original; }
        public void setOriginal(String original) { this.original = original; }

        public String getExpanded() { return expanded; }
        public void setExpanded(String expanded) { this.expanded = expanded; }
    }

    // ----------------------------------------------------------------
    // 内部值对象：引用来源
    // ----------------------------------------------------------------

    public static class Citation {
        /** 引用序号（从 1 开始） */
        private int index;
        /** 来源文件名或 URL 片段 */
        private String source;
        /** 对应 knowledge_chunk.chunk_id */
        private String chunkId;
        /** 相关性：high | medium | low */
        private String relevance;

        public Citation() {}

        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public String getChunkId() { return chunkId; }
        public void setChunkId(String chunkId) { this.chunkId = chunkId; }

        public String getRelevance() { return relevance; }
        public void setRelevance(String relevance) { this.relevance = relevance; }
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getEnrichedText() { return enrichedText; }
    public void setEnrichedText(String enrichedText) { this.enrichedText = enrichedText; }

    public List<KeyPointEnriched> getKeyPointsEnriched() { return keyPointsEnriched; }
    public void setKeyPointsEnriched(List<KeyPointEnriched> keyPointsEnriched) { this.keyPointsEnriched = keyPointsEnriched; }

    public List<Citation> getCitations() { return citations; }
    public void setCitations(List<Citation> citations) { this.citations = citations; }
}

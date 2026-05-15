package com.ppt.domain.model;

/**
 * 领域值对象：RAG 检索到的单个 Chunk。
 * 由 {@code RetrievalPort} 的各策略实现返回，传递给 {@code ContentCondensationPort}。
 */
public class RetrievedChunk {

    /** Milvus 中存储的向量 ID，同时对应 knowledge_chunk.chunk_id */
    private String chunkId;

    /** Chunk 原始文本内容 */
    private String chunkText;

    /** 余弦相似度得分 [0, 1] */
    private double score;

    /** 来源文档 UUID */
    private String docId;

    /** 来源文件名（如 "ai_healthcare_report.pdf"） */
    private String fileName;

    public RetrievedChunk() {}

    public RetrievedChunk(String chunkId, String chunkText, double score,
                          String docId, String fileName) {
        this.chunkId = chunkId;
        this.chunkText = chunkText;
        this.score = score;
        this.docId = docId;
        this.fileName = fileName;
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getChunkId() { return chunkId; }
    public void setChunkId(String chunkId) { this.chunkId = chunkId; }

    public String getChunkText() { return chunkText; }
    public void setChunkText(String chunkText) { this.chunkText = chunkText; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
}

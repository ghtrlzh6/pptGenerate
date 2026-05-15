package com.ppt.domain.model;

import java.time.LocalDateTime;

/**
 * 领域模型：知识文档（RAG 入库的文档元信息）
 */
public class KnowledgeDocument {

    private String docId;
    private String projectId;
    private String scope;           // GLOBAL | PROJECT
    private String fileName;
    private String sourceType;      // UPLOAD | WEB | MANUAL
    private String sourceUrl;
    private String description;
    private String originalText;
    private int charCount;
    private int chunkCount;
    private String embeddingModel;
    private String embeddingStatus; // PENDING | PROCESSING | DONE | FAILED
    private String embeddingError;
    private String vectorCollection;
    private LocalDateTime createdAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getDocId() { return docId; }
    public void setDocId(String docId) { this.docId = docId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getOriginalText() { return originalText; }
    public void setOriginalText(String originalText) { this.originalText = originalText; }

    public int getCharCount() { return charCount; }
    public void setCharCount(int charCount) { this.charCount = charCount; }

    public int getChunkCount() { return chunkCount; }
    public void setChunkCount(int chunkCount) { this.chunkCount = chunkCount; }

    public String getEmbeddingModel() { return embeddingModel; }
    public void setEmbeddingModel(String embeddingModel) { this.embeddingModel = embeddingModel; }

    public String getEmbeddingStatus() { return embeddingStatus; }
    public void setEmbeddingStatus(String embeddingStatus) { this.embeddingStatus = embeddingStatus; }

    public String getEmbeddingError() { return embeddingError; }
    public void setEmbeddingError(String embeddingError) { this.embeddingError = embeddingError; }

    public String getVectorCollection() { return vectorCollection; }
    public void setVectorCollection(String vectorCollection) { this.vectorCollection = vectorCollection; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

package com.ppt.domain.port;

import com.ppt.domain.model.KnowledgeDocument;

import java.util.List;
import java.util.Optional;

/**
 * 端口接口：知识文档仓储
 */
public interface KnowledgeDocumentRepository {

    void save(KnowledgeDocument document);

    Optional<KnowledgeDocument> findByDocId(String docId);

    List<KnowledgeDocument> findByProjectId(String projectId);

    List<KnowledgeDocument> findByScope(String scope);

    List<KnowledgeDocument> findAll(int offset, int limit);

    long countAll();

    void updateEmbeddingStatus(String docId, String status, String error);

    void updateChunkCount(String docId, int chunkCount);

    void softDelete(String docId);
}

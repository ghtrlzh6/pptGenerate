package com.ppt.domain.port;

/**
 * 端口接口：文档索引（RAG 入库）
 * 实现由 rag-adapter 的 DocumentIndexingService 提供。
 */
public interface DocumentIndexingPort {

    /**
     * 对指定文档执行全量索引：分块 → Embedding → 写 Milvus → 写 knowledge_chunk → 更新状态
     *
     * @param docId 文档 UUID
     */
    void indexDocument(String docId);
}

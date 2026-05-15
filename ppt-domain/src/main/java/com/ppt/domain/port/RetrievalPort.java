package com.ppt.domain.port;

import com.ppt.domain.model.RetrievedChunk;

import java.util.List;

/**
 * 端口接口：RAG 向量检索
 * 由基础设施层（rag-adapter）实现，封装 Milvus 向量检索细节。
 */
public interface RetrievalPort {

    /**
     * SINGLE_QUERY 策略：embed(query) → Milvus top-K 检索 → 过滤阈值 → 返回结果。
     *
     * @param query               检索查询文本（通常为页面标题或改写后查询）
     * @param topK                最大返回 chunk 数量
     * @param similarityThreshold 余弦相似度过滤阈值（低于阈值的结果将被丢弃）
     * @return 按相似度降序排列的 chunk 列表
     */
    List<RetrievedChunk> retrieveSingleQuery(String query, int topK, float similarityThreshold);
}

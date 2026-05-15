package com.ppt.domain.port;

import com.ppt.domain.model.RetrievedChunk;

import java.util.List;

/**
 * 端口接口：检索日志持久化
 * 由基础设施层（persistence-adapter）实现。
 */
public interface RetrievalLogPort {

    /**
     * 写入一条检索操作日志。
     *
     * @param projectId           项目 UUID
     * @param pageId              触发检索的页面 UUID
     * @param retrievalStrategy   检索策略（SINGLE_QUERY / MULTI_QUERY / HYDE）
     * @param originalQuery       原始查询（页面标题）
     * @param chunks              实际检索到的 chunks
     * @param topK                实际取 top-K
     * @param similarityThreshold 相似度阈值
     * @param durationMs          检索耗时（毫秒）
     */
    void log(String projectId, String pageId, String retrievalStrategy,
             String originalQuery, List<RetrievedChunk> chunks,
             int topK, float similarityThreshold, long durationMs);
}

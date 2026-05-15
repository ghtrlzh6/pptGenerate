package com.ppt.domain.port;

import com.ppt.domain.model.EnrichedContent;

import java.util.Optional;

/**
 * 端口接口：页面内容持久化
 * 由基础设施层（persistence-adapter）实现。
 */
public interface PageContentRepository {

    /**
     * 保存或更新页面的 RAG 补全内容（upsert by page_id）。
     *
     * @param pageId              页面 UUID
     * @param projectId           项目 UUID
     * @param enrichedContent     LLM 浓缩结果
     * @param retrievalQueries    实际使用的检索查询列表（JSON 格式）
     * @param condensationModel   使用的模型 ID
     * @param condensationStrategy 检索策略
     */
    void saveOrUpdate(String pageId, String projectId,
                      EnrichedContent enrichedContent,
                      java.util.List<String> retrievalQueries,
                      String condensationModel,
                      String condensationStrategy);

    /**
     * 按 pageId 查询扩写文本（用于 PPTX 生成时替换 keyPoints）。
     *
     * @param pageId 页面 UUID
     * @return 扩写文本，若无则 empty
     */
    Optional<String> findEnrichedTextByPageId(String pageId);

    /**
     * 按 pageId 查询完整扩写内容（含 citations）。
     *
     * @param pageId 页面 UUID
     * @return 完整内容对象，若无则 empty
     */
    Optional<EnrichedContent> findContentByPageId(String pageId);
}

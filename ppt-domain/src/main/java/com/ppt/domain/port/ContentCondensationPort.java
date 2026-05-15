package com.ppt.domain.port;

import com.ppt.domain.model.EnrichedContent;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.RetrievedChunk;

import java.util.List;

/**
 * 端口接口：内容浓缩
 * 由领域服务 {@code ContentCondensationService} 实现，
 * 接收 RAG 检索到的 chunks，调用 LLM 浓缩为单页 PPT 精炼内容。
 */
public interface ContentCondensationPort {

    /**
     * 将检索到的 chunks 浓缩为单页 PPT 扩写内容。
     *
     * @param page           目标页面（提供 headline、keyPoints）
     * @param chunks         RAG 检索到的相关 chunk 列表（已按相似度降序排列）
     * @param targetAudience 目标受众（用于 Prompt 上下文）
     * @param modelId        执行浓缩的模型 ID（如 deepseek-chat）
     * @return 浓缩结果，含扩写文本、要点扩写、引用来源
     */
    EnrichedContent condense(OutlinePage page, List<RetrievedChunk> chunks,
                             String targetAudience, String modelId);
}

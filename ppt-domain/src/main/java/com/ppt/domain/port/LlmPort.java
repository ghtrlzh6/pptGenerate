package com.ppt.domain.port;

import com.ppt.common.enums.ModelProvider;
import com.ppt.domain.model.GeneratedOutline;

/**
 * 端口接口：LLM 调用
 * 由基础设施层（llm-adapter）实现，封装 LangChain4j 多模型适配细节。
 * 领域层通过此接口调用 LLM，不感知具体 SDK。
 */
public interface LlmPort {

    /**
     * 调用 LLM 生成大纲
     *
     * @param systemPrompt  系统提示词（策略级指令）
     * @param userPrompt    用户提示词（含主题/文档内容）
     * @param modelProvider 模型提供商（DEEPSEEK / QWEN / GLM）
     * @param modelId       具体模型版本，如 deepseek-chat
     * @param temperature   采样温度
     * @param topP          top-p 采样参数
     * @return LLM 原始输出（JSON 字符串），由调用方负责解析和校验
     */
    String generateOutlineRaw(String systemPrompt,
                               String userPrompt,
                               ModelProvider modelProvider,
                               String modelId,
                               double temperature,
                               double topP);

    /**
     * 通用文本生成（用于查询改写、内容浓缩等场景）
     *
     * @param systemPrompt  系统提示词
     * @param userPrompt    用户提示词
     * @param modelProvider 模型提供商
     * @param modelId       具体模型版本
     * @return LLM 输出文本
     */
    String generate(String systemPrompt,
                    String userPrompt,
                    ModelProvider modelProvider,
                    String modelId);
}

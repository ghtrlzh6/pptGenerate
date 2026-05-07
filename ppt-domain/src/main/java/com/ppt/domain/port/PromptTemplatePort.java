package com.ppt.domain.port;

import com.ppt.domain.model.PromptTemplate;

import java.util.Optional;

/**
 * 端口接口：Prompt 模板查询
 * 由基础设施层（persistence-adapter 或 cache-adapter）实现。
 */
public interface PromptTemplatePort {

    /**
     * 按生成类型 + 策略 + 语言查询激活的最新模板
     *
     * @param genType        生成类型（如 OUTLINE）
     * @param promptStrategy 策略（如 COT）
     * @param language       语言（如 ZH）
     * @return 模板，不存在时返回 empty
     */
    Optional<PromptTemplate> findActiveTemplate(String genType, String promptStrategy, String language);
}

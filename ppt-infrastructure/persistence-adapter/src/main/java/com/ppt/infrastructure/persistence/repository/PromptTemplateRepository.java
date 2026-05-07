package com.ppt.infrastructure.persistence.repository;

import com.ppt.domain.model.PromptTemplate;
import com.ppt.domain.port.PromptTemplatePort;
import com.ppt.infrastructure.persistence.dataobject.PromptTemplateDO;
import com.ppt.infrastructure.persistence.mapper.PromptTemplateMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 仓储实现：Prompt 模板持久化（MyBatis-Plus），实现领域端口 {@link PromptTemplatePort}。
 * 负责 DO ↔ 领域对象转换，以及对 prompt_template 表的 CRUD。
 */
@Repository
public class PromptTemplateRepository implements PromptTemplatePort {

    private final PromptTemplateMapper mapper;

    public PromptTemplateRepository(PromptTemplateMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 按生成类型 + 策略 + 语言查询激活的最新模板
     *
     * @param genType        生成类型（如 OUTLINE）
     * @param promptStrategy 策略（如 COT）
     * @param language       语言（如 ZH）
     * @return 模板，不存在时返回 empty
     */
    public Optional<PromptTemplate> findActiveTemplate(String genType,
                                                        String promptStrategy,
                                                        String language) {
        PromptTemplateDO doObj = mapper.findActiveByTypeStrategyLang(genType, promptStrategy, language);
        return Optional.ofNullable(doObj).map(this::toDomain);
    }

    /**
     * 按 templateId 查询
     */
    public Optional<PromptTemplate> findByTemplateId(String templateId) {
        return mapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PromptTemplateDO>()
                        .eq(PromptTemplateDO::getTemplateId, templateId)
                        .eq(PromptTemplateDO::getIsActive, true)
        ).stream().findFirst().map(this::toDomain);
    }

    // ----------------------------------------------------------------
    // 转换
    // ----------------------------------------------------------------

    private PromptTemplate toDomain(PromptTemplateDO doObj) {
        PromptTemplate template = new PromptTemplate();
        template.setTemplateId(doObj.getTemplateId());
        template.setTemplateName(doObj.getTemplateName());
        template.setGenType(doObj.getGenType());
        template.setPromptStrategy(doObj.getPromptStrategy());
        template.setLanguage(doObj.getLanguage());
        template.setSystemTemplate(doObj.getSystemTemplate());
        template.setUserTemplate(doObj.getUserTemplate());
        template.setFewShotExamples(doObj.getFewShotExamples());
        template.setTemplateVariables(doObj.getTemplateVariables());
        template.setActive(Boolean.TRUE.equals(doObj.getIsActive()));
        template.setVersion(doObj.getVersion() != null ? doObj.getVersion() : 1);
        template.setCreatedAt(doObj.getCreatedAt());
        template.setUpdatedAt(doObj.getUpdatedAt());
        return template;
    }
}

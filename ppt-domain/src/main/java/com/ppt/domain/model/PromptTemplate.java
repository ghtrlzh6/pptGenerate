package com.ppt.domain.model;

import java.time.LocalDateTime;

/**
 * 领域值对象：Prompt 模板
 * 对应数据库表 prompt_template
 * 通过 Redis 缓存（Key：prompt:template:{genType}:{strategy}:{lang}，TTL 10min）
 */
public class PromptTemplate {

    /** 模板业务主键（UUID） */
    private String templateId;

    /**
     * 模板名称标识，如 outline_cot_zh
     * 与 (prompt_strategy, language) 联合唯一
     */
    private String templateName;

    /**
     * 生成类型
     * OUTLINE | CONTENT | QUERY_REWRITE | CONDENSATION | EVAL_JUDGE
     */
    private String genType;

    /**
     * Prompt 策略
     * COT | FEW_SHOT | COT_FEW_SHOT | SINGLE | HYDE | FACTUAL_ACCURACY | NARRATIVE_FLOW
     */
    private String promptStrategy;

    /** 语言：ZH | EN */
    private String language;

    /** FreeMarker 格式的 system prompt 模板 */
    private String systemTemplate;

    /** FreeMarker 格式的 user prompt 模板 */
    private String userTemplate;

    /**
     * Few-Shot 示例列表（JSON 字符串，未解析）
     * 格式：[{input: "...", reasoning: "...", output: "..."}]
     */
    private String fewShotExamples;

    /**
     * 模板变量说明（JSON 字符串，未解析）
     * 格式：[{name, type, description, required}]
     */
    private String templateVariables;

    /** 是否启用 */
    private boolean isActive;

    /** 版本号，修改时递增 */
    private int version;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ----------------------------------------------------------------
    // 静态工厂
    // ----------------------------------------------------------------

    /**
     * 构建缓存 Key
     * 格式：prompt:template:{genType}:{strategy}:{lang}
     */
    public static String buildCacheKey(String genType, String promptStrategy, String language) {
        return String.format("prompt:template:%s:%s:%s",
                genType.toLowerCase(),
                promptStrategy.toLowerCase(),
                language.toLowerCase());
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getTemplateId() { return templateId; }
    public void setTemplateId(String templateId) { this.templateId = templateId; }

    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }

    public String getGenType() { return genType; }
    public void setGenType(String genType) { this.genType = genType; }

    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getSystemTemplate() { return systemTemplate; }
    public void setSystemTemplate(String systemTemplate) { this.systemTemplate = systemTemplate; }

    public String getUserTemplate() { return userTemplate; }
    public void setUserTemplate(String userTemplate) { this.userTemplate = userTemplate; }

    public String getFewShotExamples() { return fewShotExamples; }
    public void setFewShotExamples(String fewShotExamples) { this.fewShotExamples = fewShotExamples; }

    public String getTemplateVariables() { return templateVariables; }
    public void setTemplateVariables(String templateVariables) { this.templateVariables = templateVariables; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

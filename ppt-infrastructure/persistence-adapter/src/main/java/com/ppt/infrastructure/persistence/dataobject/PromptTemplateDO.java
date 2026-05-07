package com.ppt.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 数据对象（DO）：prompt_template 表
 * 只用于持久化层，不暴露给领域层。
 */
@TableName("prompt_template")
public class PromptTemplateDO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("template_id")
    private String templateId;

    @TableField("template_name")
    private String templateName;

    @TableField("gen_type")
    private String genType;

    @TableField("prompt_strategy")
    private String promptStrategy;

    @TableField("language")
    private String language;

    @TableField("system_template")
    private String systemTemplate;

    @TableField("user_template")
    private String userTemplate;

    @TableField("few_shot_examples")
    private String fewShotExamples;

    @TableField("template_variables")
    private String templateVariables;

    @TableField("is_active")
    private Boolean isActive;

    @TableField("version")
    private Integer version;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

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

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

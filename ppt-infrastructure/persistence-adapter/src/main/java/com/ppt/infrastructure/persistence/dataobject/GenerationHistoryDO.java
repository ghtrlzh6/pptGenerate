package com.ppt.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 数据对象（DO）：generation_history 表
 * 记录所有 LLM 调用的完整日志，用于实验复现、对比分析和调试。
 */
@TableName("generation_history")
public class GenerationHistoryDO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("gen_id")
    private String genId;

    @TableField("project_id")
    private String projectId;

    @TableField("gen_type")
    private String genType;

    @TableField("target_id")
    private String targetId;

    @TableField("model_provider")
    private String modelProvider;

    @TableField("model_id")
    private String modelId;

    @TableField("prompt_strategy")
    private String promptStrategy;

    @TableField("system_prompt")
    private String systemPrompt;

    @TableField("user_prompt")
    private String userPrompt;

    @TableField("raw_response")
    private String rawResponse;

    @TableField("parsed_success")
    private Boolean parsedSuccess;

    @TableField("parse_error")
    private String parseError;

    @TableField("retry_count")
    private Integer retryCount;

    @TableField("input_tokens")
    private Integer inputTokens;

    @TableField("output_tokens")
    private Integer outputTokens;

    @TableField("duration_ms")
    private Integer durationMs;

    @TableField("temperature")
    private Double temperature;

    @TableField("created_at")
    private LocalDateTime createdAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getGenId() { return genId; }
    public void setGenId(String genId) { this.genId = genId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public String getGenType() { return genType; }
    public void setGenType(String genType) { this.genType = genType; }

    public String getTargetId() { return targetId; }
    public void setTargetId(String targetId) { this.targetId = targetId; }

    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }

    public String getModelId() { return modelId; }
    public void setModelId(String modelId) { this.modelId = modelId; }

    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }

    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }

    public String getUserPrompt() { return userPrompt; }
    public void setUserPrompt(String userPrompt) { this.userPrompt = userPrompt; }

    public String getRawResponse() { return rawResponse; }
    public void setRawResponse(String rawResponse) { this.rawResponse = rawResponse; }

    public Boolean getParsedSuccess() { return parsedSuccess; }
    public void setParsedSuccess(Boolean parsedSuccess) { this.parsedSuccess = parsedSuccess; }

    public String getParseError() { return parseError; }
    public void setParseError(String parseError) { this.parseError = parseError; }

    public Integer getRetryCount() { return retryCount; }
    public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }

    public Integer getInputTokens() { return inputTokens; }
    public void setInputTokens(Integer inputTokens) { this.inputTokens = inputTokens; }

    public Integer getOutputTokens() { return outputTokens; }
    public void setOutputTokens(Integer outputTokens) { this.outputTokens = outputTokens; }

    public Integer getDurationMs() { return durationMs; }
    public void setDurationMs(Integer durationMs) { this.durationMs = durationMs; }

    public Double getTemperature() { return temperature; }
    public void setTemperature(Double temperature) { this.temperature = temperature; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}

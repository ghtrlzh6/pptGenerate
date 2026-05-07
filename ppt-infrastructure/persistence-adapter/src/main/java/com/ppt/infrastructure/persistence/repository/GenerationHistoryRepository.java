package com.ppt.infrastructure.persistence.repository;

import com.ppt.infrastructure.persistence.dataobject.GenerationHistoryDO;
import com.ppt.infrastructure.persistence.mapper.GenerationHistoryMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 生成历史仓库：持久化 LLM 调用日志到 {@code generation_history} 表。
 */
@Repository
public class GenerationHistoryRepository {

    private final GenerationHistoryMapper mapper;

    public GenerationHistoryRepository(GenerationHistoryMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * 保存一条生成历史记录。
     *
     * @param projectId      项目 ID
     * @param genType        生成类型（OUTLINE / QUERY_REWRITE / CONDENSATION 等）
     * @param modelProvider  模型提供商枚举名
     * @param modelId        模型版本
     * @param promptStrategy 提示策略枚举名
     * @param systemPrompt   实际发送的 system prompt
     * @param userPrompt     实际发送的 user prompt
     * @param rawResponse    LLM 原始返回内容
     * @param parsedSuccess  JSON 解析是否成功
     * @param parseError     解析失败原因（成功时传 null）
     * @param retryCount     本次调用的重试次数
     * @param durationMs     LLM 调用总耗时（毫秒）
     * @param temperature    采样温度
     */
    public void save(String projectId,
                     String genType,
                     String modelProvider,
                     String modelId,
                     String promptStrategy,
                     String systemPrompt,
                     String userPrompt,
                     String rawResponse,
                     boolean parsedSuccess,
                     String parseError,
                     int retryCount,
                     int durationMs,
                     double temperature) {
        GenerationHistoryDO record = new GenerationHistoryDO();
        record.setGenId(UUID.randomUUID().toString());
        record.setProjectId(projectId);
        record.setGenType(genType);
        record.setModelProvider(modelProvider);
        record.setModelId(modelId);
        record.setPromptStrategy(promptStrategy);
        record.setSystemPrompt(systemPrompt);
        record.setUserPrompt(userPrompt);
        record.setRawResponse(rawResponse);
        record.setParsedSuccess(parsedSuccess);
        record.setParseError(parseError);
        record.setRetryCount(retryCount);
        record.setInputTokens(0);
        record.setOutputTokens(0);
        record.setDurationMs(durationMs);
        record.setTemperature(temperature);
        record.setCreatedAt(LocalDateTime.now());
        mapper.insert(record);
    }
}

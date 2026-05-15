package com.ppt.infrastructure.llm.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
public class LangChain4jConfig {

    @Bean
    @Qualifier("deepseekChatModel")
    public ChatLanguageModel deepseekChatModel(
            @Value("${langchain4j.open-ai.chat-model.api-key}") String apiKey,
            @Value("${langchain4j.open-ai.chat-model.base-url}") String baseUrl,
            @Value("${langchain4j.open-ai.chat-model.model-name}") String modelName,
            @Value("${langchain4j.open-ai.chat-model.temperature:0.7}") double temperature,
            @Value("${langchain4j.open-ai.chat-model.max-tokens:4096}") Integer maxTokens,
            @Value("${langchain4j.open-ai.chat-model.timeout:60s}") Duration timeout) {
        return OpenAiChatModel.builder()
            .apiKey(apiKey)
            .baseUrl(baseUrl)
            .modelName(modelName)
            .temperature(temperature)
            .maxTokens(maxTokens)
            .timeout(timeout)
            .build();
    }

    @Bean
    @Qualifier("qwenChatModel")
    public ChatLanguageModel qwenChatModel(
            @Value("${langchain4j.dashscope.chat-model.api-key}") String apiKey,
            @Value("${langchain4j.dashscope.chat-model.model-name}") String modelName,
            @Value("${langchain4j.dashscope.chat-model.temperature:0.7}") double temperature,
            @Value("${langchain4j.dashscope.chat-model.max-tokens:4096}") Integer maxTokens,
            @Value("${langchain4j.dashscope.chat-model.timeout:60s}") Duration timeout) {
        return OpenAiChatModel.builder()
            .apiKey(apiKey)
            .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
            .modelName(modelName)
            .temperature(temperature)
            .maxTokens(maxTokens)
            .timeout(timeout)
            .build();
    }

    @Bean
    @Qualifier("glmChatModel")
    public ChatLanguageModel glmChatModel(
            @Value("${app.llm.glm.api-key}") String apiKey,
            @Value("${app.llm.glm.base-url}") String baseUrl,
            @Value("${app.llm.glm.model-name}") String modelName,
            @Value("${langchain4j.open-ai.chat-model.temperature:0.7}") double temperature,
            @Value("${langchain4j.open-ai.chat-model.max-tokens:4096}") Integer maxTokens,
            @Value("${langchain4j.open-ai.chat-model.timeout:60s}") Duration timeout) {
        return OpenAiChatModel.builder()
            .apiKey(apiKey)
            .baseUrl(baseUrl)
            .modelName(modelName)
            .temperature(temperature)
            .maxTokens(maxTokens)
            .timeout(timeout)
            .build();
    }

    // ----------------------------------------------------------------
    // Embedding Model（Qwen text-embedding-v3 via DashScope OpenAI-compatible API）
    // ----------------------------------------------------------------

    @Bean
    @Lazy
    @Qualifier("qwenEmbeddingModel")
    public EmbeddingModel qwenEmbeddingModel(
            @Value("${langchain4j.dashscope.chat-model.api-key:}") String apiKey,
            @Value("${langchain4j.dashscope.embedding-model.model-name:text-embedding-v3}") String modelName,
            @Value("${langchain4j.dashscope.chat-model.timeout:60s}") Duration timeout) {
        return OpenAiEmbeddingModel.builder()
            .apiKey(apiKey)
            .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
            .modelName(modelName)
            .timeout(timeout)
            .build();
    }
}

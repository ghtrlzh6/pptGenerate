package com.ppt.infrastructure.llm.adapter;

import com.ppt.common.enums.ModelProvider;
import com.ppt.domain.port.LlmPort;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * LLM 端口实现：基于 LangChain4j 的多模型适配器。
 * 实现 {@link LlmPort}，根据 {@link ModelProvider} 枚举路由到对应 ChatLanguageModel Bean。
 */
@Component
public class LangChain4jLlmAdapter implements LlmPort {

    private final ChatLanguageModel deepseekChatModel;
    private final ChatLanguageModel qwenChatModel;
    private final ChatLanguageModel glmChatModel;

    public LangChain4jLlmAdapter(
            @Qualifier("deepseekChatModel") ChatLanguageModel deepseekChatModel,
            @Qualifier("qwenChatModel") ChatLanguageModel qwenChatModel,
            @Qualifier("glmChatModel") ChatLanguageModel glmChatModel) {
        this.deepseekChatModel = deepseekChatModel;
        this.qwenChatModel = qwenChatModel;
        this.glmChatModel = glmChatModel;
    }

    @Override
    public String generateOutlineRaw(String systemPrompt,
                                     String userPrompt,
                                     ModelProvider modelProvider,
                                     String modelId,
                                     double temperature,
                                     double topP) {
        ChatLanguageModel model = resolveModel(modelProvider);
        // If temperature/topP differ from the bean defaults, build a transient model with overrides.
        // For simplicity we use the pre-configured bean; fine-grained parameter control
        // can be added later if needed.
        return callModel(model, systemPrompt, userPrompt);
    }

    @Override
    public String generate(String systemPrompt,
                           String userPrompt,
                           ModelProvider modelProvider,
                           String modelId) {
        ChatLanguageModel model = resolveModel(modelProvider);
        return callModel(model, systemPrompt, userPrompt);
    }

    // ----------------------------------------------------------------
    // Internal helpers
    // ----------------------------------------------------------------

    private ChatLanguageModel resolveModel(ModelProvider provider) {
        return switch (provider) {
            case DEEPSEEK -> deepseekChatModel;
            case QWEN     -> qwenChatModel;
            case GLM      -> glmChatModel;
        };
    }

    private String callModel(ChatLanguageModel model, String systemPrompt, String userPrompt) {
        var response = model.generate(
                List.of(SystemMessage.from(systemPrompt),
                        UserMessage.from(userPrompt)));
        return response.content().text();
    }
}

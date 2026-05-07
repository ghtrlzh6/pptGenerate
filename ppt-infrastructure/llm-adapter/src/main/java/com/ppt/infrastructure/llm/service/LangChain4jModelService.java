package com.ppt.infrastructure.llm.service;

import com.ppt.application.model.ModelService;
import com.ppt.common.dto.model.ModelInfo;
import com.ppt.common.dto.model.ModelTestResult;
import com.ppt.common.enums.ModelProvider;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LangChain4jModelService implements ModelService {

    private final ChatLanguageModel deepseekChatModel;
    private final ChatLanguageModel qwenChatModel;
    private final ChatLanguageModel glmChatModel;
    private final Map<String, ModelInfo> baseModels;
    private final AtomicReference<String> defaultModelId;
    private final String deepseekModelId;
    private final String qwenModelId;
    private final String glmModelId;

    public LangChain4jModelService(
            @Qualifier("deepseekChatModel") ChatLanguageModel deepseekChatModel,
            @Qualifier("qwenChatModel") ChatLanguageModel qwenChatModel,
            @Qualifier("glmChatModel") ChatLanguageModel glmChatModel,
            @Value("${langchain4j.open-ai.chat-model.model-name}") String deepseekModelId,
            @Value("${langchain4j.dashscope.chat-model.model-name}") String qwenModelId,
            @Value("${app.llm.glm.model-name}") String glmModelId) {
        this.deepseekChatModel = deepseekChatModel;
        this.qwenChatModel = qwenChatModel;
        this.glmChatModel = glmChatModel;
        this.deepseekModelId = deepseekModelId;
        this.qwenModelId = qwenModelId;
        this.glmModelId = glmModelId;
        this.baseModels = buildBaseModels();
        this.defaultModelId = new AtomicReference<>(deepseekModelId);
    }

    @Override
    public List<ModelInfo> listModels() {
        List<ModelInfo> models = new ArrayList<>();
        for (ModelInfo info : baseModels.values()) {
            models.add(copyWithDefault(info, info.getModelId().equals(defaultModelId.get())));
        }
        return models;
    }

    @Override
    public ModelTestResult testModel(ModelProvider provider, String modelId) {
        ChatLanguageModel model = resolveModel(provider, modelId);
        if (model == null) {
            return new ModelTestResult(provider, modelId, 0L, false,
                "Unsupported provider or modelId");
        }

        long start = System.nanoTime();
        try {
            ModelTestAiService aiService = AiServices.builder(ModelTestAiService.class)
                .chatLanguageModel(model)
                .build();
            String response = aiService.chat("Hello, please introduce yourself in one sentence.");
            long latencyMs = (System.nanoTime() - start) / 1_000_000;
            return new ModelTestResult(provider, modelId, latencyMs, true, response);
        } catch (Exception ex) {
            long latencyMs = (System.nanoTime() - start) / 1_000_000;
            return new ModelTestResult(provider, modelId, latencyMs, false, ex.getMessage());
        }
    }

    @Override
    public boolean setDefaultModel(String modelId) {
        if (baseModels.containsKey(modelId)) {
            defaultModelId.set(modelId);
            return true;
        }
        return false;
    }

    private ChatLanguageModel resolveModel(ModelProvider provider, String modelId) {
        if (provider == null || modelId == null) {
            return null;
        }
        return switch (provider) {
            case DEEPSEEK -> deepseekModelId.equals(modelId) ? deepseekChatModel : null;
            case QWEN -> qwenModelId.equals(modelId) ? qwenChatModel : null;
            case GLM -> glmModelId.equals(modelId) ? glmChatModel : null;
        };
    }

    private Map<String, ModelInfo> buildBaseModels() {
        Map<String, ModelInfo> models = new LinkedHashMap<>();
        models.put(deepseekModelId, new ModelInfo(
            ModelProvider.DEEPSEEK,
            deepseekModelId,
            "DeepSeek Chat",
            false,
            List.of("OUTLINE", "CONTENT", "JUDGE")
        ));
        models.put(qwenModelId, new ModelInfo(
            ModelProvider.QWEN,
            qwenModelId,
            "Qwen Plus",
            false,
            List.of("OUTLINE", "CONTENT", "EMBEDDING")
        ));
        models.put(glmModelId, new ModelInfo(
            ModelProvider.GLM,
            glmModelId,
            "GLM 4",
            false,
            List.of("OUTLINE", "CONTENT", "JUDGE")
        ));
        return models;
    }

    private ModelInfo copyWithDefault(ModelInfo info, boolean isDefault) {
        return new ModelInfo(
            info.getProvider(),
            info.getModelId(),
            info.getDisplayName(),
            isDefault,
            info.getSupportedFeatures()
        );
    }

    interface ModelTestAiService {
        @UserMessage("{{input}}")
        String chat(@V("input") String input);
    }
}

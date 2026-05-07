package com.ppt.api.dto.request;

import com.ppt.common.enums.ModelProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ModelTestRequest {
    @NotNull(message = "provider must not be null")
    private ModelProvider provider;

    @NotBlank(message = "modelId must not be blank")
    private String modelId;

    public ModelProvider getProvider() {
        return provider;
    }

    public void setProvider(ModelProvider provider) {
        this.provider = provider;
    }

    public String getModelId() {
        return modelId;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId;
    }
}

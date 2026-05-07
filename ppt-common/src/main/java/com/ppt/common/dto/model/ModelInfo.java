package com.ppt.common.dto.model;

import com.ppt.common.enums.ModelProvider;
import java.util.List;

public class ModelInfo {
    private ModelProvider provider;
    private String modelId;
    private String displayName;
    private boolean isDefault;
    private List<String> supportedFeatures;

    public ModelInfo() {
    }

    public ModelInfo(ModelProvider provider, String modelId, String displayName, boolean isDefault,
                     List<String> supportedFeatures) {
        this.provider = provider;
        this.modelId = modelId;
        this.displayName = displayName;
        this.isDefault = isDefault;
        this.supportedFeatures = supportedFeatures;
    }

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

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean aDefault) {
        isDefault = aDefault;
    }

    public List<String> getSupportedFeatures() {
        return supportedFeatures;
    }

    public void setSupportedFeatures(List<String> supportedFeatures) {
        this.supportedFeatures = supportedFeatures;
    }
}

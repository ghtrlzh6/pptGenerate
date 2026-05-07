package com.ppt.common.dto.model;

import com.ppt.common.enums.ModelProvider;

public class ModelTestResult {
    private ModelProvider provider;
    private String modelId;
    private long latencyMs;
    private boolean success;
    private String sampleResponse;

    public ModelTestResult() {
    }

    public ModelTestResult(ModelProvider provider, String modelId, long latencyMs, boolean success,
                           String sampleResponse) {
        this.provider = provider;
        this.modelId = modelId;
        this.latencyMs = latencyMs;
        this.success = success;
        this.sampleResponse = sampleResponse;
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

    public long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getSampleResponse() {
        return sampleResponse;
    }

    public void setSampleResponse(String sampleResponse) {
        this.sampleResponse = sampleResponse;
    }
}

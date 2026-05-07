package com.ppt.api.dto.response;

import com.ppt.common.dto.model.ModelTestResult;
import com.ppt.common.enums.ModelProvider;

public class ModelTestResponse {
    private ModelProvider provider;
    private String modelId;
    private long latencyMs;
    private boolean success;
    private String sampleResponse;

    public static ModelTestResponse fromResult(ModelTestResult result) {
        ModelTestResponse response = new ModelTestResponse();
        response.setProvider(result.getProvider());
        response.setModelId(result.getModelId());
        response.setLatencyMs(result.getLatencyMs());
        response.setSuccess(result.isSuccess());
        response.setSampleResponse(result.getSampleResponse());
        return response;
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

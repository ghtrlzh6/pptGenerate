package com.ppt.application.model;

import com.ppt.common.dto.model.ModelInfo;
import com.ppt.common.dto.model.ModelTestResult;
import com.ppt.common.enums.ModelProvider;
import java.util.List;

public interface ModelService {
    List<ModelInfo> listModels();

    ModelTestResult testModel(ModelProvider provider, String modelId);

    boolean setDefaultModel(String modelId);
}

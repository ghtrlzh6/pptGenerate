package com.ppt.api.controller;

import com.ppt.api.dto.request.ModelTestRequest;
import com.ppt.api.dto.response.ApiResponse;
import com.ppt.api.dto.response.ModelTestResponse;
import com.ppt.application.model.ModelService;
import com.ppt.common.dto.model.ModelInfo;
import com.ppt.common.dto.model.ModelTestResult;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/models")
@Validated
public class ModelController {

    private final ModelService modelService;

    public ModelController(ModelService modelService) {
        this.modelService = modelService;
    }

    @GetMapping
    public ApiResponse<List<ModelInfo>> listModels() {
        return ApiResponse.ok(modelService.listModels());
    }

    @PostMapping("/test")
    public ApiResponse<ModelTestResponse> testModel(@Valid @RequestBody ModelTestRequest request) {
        ModelTestResult result = modelService.testModel(request.getProvider(), request.getModelId());
        return ApiResponse.ok(ModelTestResponse.fromResult(result));
    }

    @PutMapping("/{modelId}/default")
    public ApiResponse<Void> setDefaultModel(@PathVariable("modelId") String modelId) {
        boolean updated = modelService.setDefaultModel(modelId);
        if (!updated) {
            return ApiResponse.error(40001, "modelId not found");
        }
        return ApiResponse.ok(null);
    }
}

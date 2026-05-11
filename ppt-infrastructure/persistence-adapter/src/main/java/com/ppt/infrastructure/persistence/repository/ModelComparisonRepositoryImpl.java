package com.ppt.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ppt.domain.port.ModelComparisonPort;
import com.ppt.infrastructure.persistence.dataobject.ModelComparisonDO;
import com.ppt.infrastructure.persistence.mapper.ModelComparisonMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 仓储实现：model_comparison 表持久化，实现领域端口 {@link ModelComparisonPort}。
 */
@Repository
public class ModelComparisonRepositoryImpl implements ModelComparisonPort {

    private static final Logger log = LoggerFactory.getLogger(ModelComparisonRepositoryImpl.class);

    private final ModelComparisonMapper mapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ModelComparisonRepositoryImpl(ModelComparisonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void saveComparison(String comparisonId,
                               String projectId,
                               String comparisonType,
                               List<Map<String, Object>> variantData) {
        try {
            ModelComparisonDO doObj = new ModelComparisonDO();
            doObj.setComparisonId(comparisonId);
            doObj.setProjectId(projectId);
            doObj.setComparisonType(comparisonType);
            doObj.setVariants(objectMapper.writeValueAsString(variantData));
            doObj.setCreatedAt(LocalDateTime.now());
            mapper.insert(doObj);
            log.info("[ModelComparison] saved: comparisonId={}, variants={}", comparisonId, variantData.size());
        } catch (JsonProcessingException e) {
            log.error("[ModelComparison] failed to serialize variants for comparisonId={}", comparisonId, e);
        }
    }

    @Override
    public Optional<Map<String, Object>> findByComparisonId(String comparisonId) {
        ModelComparisonDO doObj = mapper.selectOne(
                new LambdaQueryWrapper<ModelComparisonDO>()
                        .eq(ModelComparisonDO::getComparisonId, comparisonId)
                        .last("LIMIT 1"));
        if (doObj == null) return Optional.empty();

        try {
            Map<String, Object> result = new HashMap<>();
            result.put("comparisonId", doObj.getComparisonId());
            result.put("projectId", doObj.getProjectId());
            result.put("comparisonType", doObj.getComparisonType());
            result.put("winner", doObj.getWinner());
            result.put("createdAt", doObj.getCreatedAt() != null ? doObj.getCreatedAt().toString() : null);
            if (doObj.getVariants() != null) {
                result.put("variants", objectMapper.readValue(doObj.getVariants(),
                        new TypeReference<List<Map<String, Object>>>() {}));
            }
            return Optional.of(result);
        } catch (JsonProcessingException e) {
            log.error("[ModelComparison] failed to deserialize variants for comparisonId={}", comparisonId, e);
            return Optional.empty();
        }
    }

    @Override
    public void updateWinner(String comparisonId, String winnerModelId) {
        mapper.update(null, new LambdaUpdateWrapper<ModelComparisonDO>()
                .eq(ModelComparisonDO::getComparisonId, comparisonId)
                .set(ModelComparisonDO::getWinner, winnerModelId));
        log.info("[ModelComparison] winner set: comparisonId={}, winner={}", comparisonId, winnerModelId);
    }
}


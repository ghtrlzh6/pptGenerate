package com.ppt.domain.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 领域端口：多模型/多策略对比持久化。
 */
public interface ModelComparisonPort {

    /**
     * 保存对比结果。
     */
    void saveComparison(String comparisonId,
                        String projectId,
                        String comparisonType,
                        List<Map<String, Object>> variantData);

    /**
     * 按 comparisonId 查询对比记录，返回包含所有字段的 Map（raw）。
     * 若不存在则返回 empty。
     */
    Optional<Map<String, Object>> findByComparisonId(String comparisonId);

    /**
     * 记录获胜 variant 的 modelId。
     */
    void updateWinner(String comparisonId, String winnerModelId);
}

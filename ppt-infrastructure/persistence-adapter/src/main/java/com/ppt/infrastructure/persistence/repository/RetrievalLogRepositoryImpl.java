package com.ppt.infrastructure.persistence.repository;

import com.ppt.domain.model.RetrievedChunk;
import com.ppt.domain.port.RetrievalLogPort;
import com.ppt.infrastructure.persistence.dataobject.RetrievalLogDO;
import com.ppt.infrastructure.persistence.mapper.RetrievalLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 持久化实现：RAG 检索日志（retrieval_log）
 */
@Repository
public class RetrievalLogRepositoryImpl implements RetrievalLogPort {

    private static final Logger log = LoggerFactory.getLogger(RetrievalLogRepositoryImpl.class);
    private final RetrievalLogMapper mapper;

    public RetrievalLogRepositoryImpl(RetrievalLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void log(String projectId, String pageId, String retrievalStrategy,
                    String originalQuery, List<RetrievedChunk> chunks,
                    int topK, float similarityThreshold, long durationMs) {
        try {
            RetrievalLogDO entity = new RetrievalLogDO();
            entity.setLogId(UUID.randomUUID().toString());
            entity.setProjectId(projectId);
            entity.setPageId(pageId);
            entity.setRetrievalStrategy(retrievalStrategy);
            entity.setOriginalQuery(originalQuery);
            entity.setTopK(topK);
            entity.setSimilarityThreshold(BigDecimal.valueOf(similarityThreshold));
            entity.setWebSearchUsed(false);
            entity.setDurationMs((int) Math.min(durationMs, Integer.MAX_VALUE));
            entity.setCreatedAt(LocalDateTime.now());

            if (chunks != null && !chunks.isEmpty()) {
                List<String> chunkIds = chunks.stream()
                        .map(RetrievedChunk::getChunkId)
                        .collect(Collectors.toList());
                entity.setRetrievedChunkIds(chunkIds);
            }

            mapper.insert(entity);
        } catch (Exception e) {
            // Log but don't fail the main flow
            log.warn("[RetrievalLog] Failed to save log for pageId={}: {}", pageId, e.getMessage());
        }
    }
}

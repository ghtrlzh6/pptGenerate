package com.ppt.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ppt.domain.model.EnrichedContent;
import com.ppt.domain.port.PageContentRepository;
import com.ppt.infrastructure.persistence.dataobject.PptPageContentDO;
import com.ppt.infrastructure.persistence.mapper.PptPageContentMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 持久化实现：页面 RAG 内容（ppt_page_content）
 */
@Repository
public class PageContentRepositoryImpl implements PageContentRepository {

    private static final Logger log = LoggerFactory.getLogger(PageContentRepositoryImpl.class);
    private final PptPageContentMapper mapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public PageContentRepositoryImpl(PptPageContentMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void saveOrUpdate(String pageId, String projectId,
                              EnrichedContent enrichedContent,
                              List<String> retrievalQueries,
                              String condensationModel,
                              String condensationStrategy) {

        PptPageContentDO existing = findByPageId(pageId);

        PptPageContentDO entity = (existing != null) ? existing : new PptPageContentDO();
        entity.setPageId(pageId);
        entity.setProjectId(projectId);
        entity.setEnrichedText(enrichedContent.getEnrichedText());
        entity.setRetrievalQueries(retrievalQueries);
        entity.setCondensationModel(condensationModel);
        entity.setCondensationStrategy(condensationStrategy);
        entity.setTokenCount(countTokens(enrichedContent.getEnrichedText()));
        entity.setVersion(existing == null ? 1 : (existing.getVersion() != null ? existing.getVersion() + 1 : 1));

        // Map keyPointsEnriched
        if (enrichedContent.getKeyPointsEnriched() != null) {
            List<Map<String, Object>> kpeMaps = enrichedContent.getKeyPointsEnriched().stream()
                    .map(kpe -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("original", kpe.getOriginal());
                        m.put("expanded", kpe.getExpanded());
                        return m;
                    })
                    .collect(Collectors.toList());
            entity.setKeyPointsEnriched(kpeMaps);
        }

        // Map citations
        if (enrichedContent.getCitations() != null) {
            List<Map<String, Object>> citMaps = enrichedContent.getCitations().stream()
                    .map(c -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("index", c.getIndex());
                        m.put("source", c.getSource());
                        m.put("chunkId", c.getChunkId());
                        m.put("relevance", c.getRelevance());
                        return m;
                    })
                    .collect(Collectors.toList());
            entity.setSourceCitations(citMaps);
        }

        LocalDateTime now = LocalDateTime.now();
        entity.setUpdatedAt(now);
        if (existing == null) {
            entity.setCreatedAt(now);
            mapper.insert(entity);
            log.debug("[PageContent] Inserted pageId={}", pageId);
        } else {
            mapper.updateById(entity);
            log.debug("[PageContent] Updated pageId={}", pageId);
        }
    }

    private PptPageContentDO findByPageId(String pageId) {
        LambdaQueryWrapper<PptPageContentDO> q = new LambdaQueryWrapper<>();
        q.eq(PptPageContentDO::getPageId, pageId).last("LIMIT 1");
        return mapper.selectOne(q);
    }

    @Override
    public Optional<String> findEnrichedTextByPageId(String pageId) {
        PptPageContentDO entity = findByPageId(pageId);
        if (entity == null || entity.getEnrichedText() == null) return Optional.empty();
        return Optional.of(entity.getEnrichedText());
    }

    @Override
    public Optional<EnrichedContent> findContentByPageId(String pageId) {
        PptPageContentDO entity = findByPageId(pageId);
        if (entity == null) return Optional.empty();

        EnrichedContent content = new EnrichedContent();
        content.setEnrichedText(entity.getEnrichedText());

        // Map keyPointsEnriched
        if (entity.getKeyPointsEnriched() != null) {
            List<EnrichedContent.KeyPointEnriched> kpes = entity.getKeyPointsEnriched().stream()
                    .map(m -> {
                        EnrichedContent.KeyPointEnriched kpe = new EnrichedContent.KeyPointEnriched();
                        kpe.setOriginal((String) m.get("original"));
                        kpe.setExpanded((String) m.get("expanded"));
                        return kpe;
                    }).collect(Collectors.toList());
            content.setKeyPointsEnriched(kpes);
        }

        // Map citations
        if (entity.getSourceCitations() != null) {
            List<EnrichedContent.Citation> citations = entity.getSourceCitations().stream()
                    .map(m -> {
                        EnrichedContent.Citation cit = new EnrichedContent.Citation();
                        if (m.get("index") instanceof Number n) cit.setIndex(n.intValue());
                        cit.setSource((String) m.get("source"));
                        cit.setChunkId((String) m.get("chunkId"));
                        cit.setRelevance((String) m.getOrDefault("relevance", "medium"));
                        return cit;
                    }).collect(Collectors.toList());
            content.setCitations(citations);
        }

        return Optional.of(content);
    }

    /** Approximate token count: 1 token ≈ 1.5 Chinese characters or 4 English chars */
    private int countTokens(String text) {
        if (text == null || text.isEmpty()) return 0;
        return (int) (text.length() / 1.5);
    }
}

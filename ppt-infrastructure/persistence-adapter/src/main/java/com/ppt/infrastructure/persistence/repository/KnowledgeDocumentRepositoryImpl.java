package com.ppt.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ppt.domain.model.KnowledgeDocument;
import com.ppt.domain.port.KnowledgeDocumentRepository;
import com.ppt.infrastructure.persistence.dataobject.KnowledgeDocumentDO;
import com.ppt.infrastructure.persistence.mapper.KnowledgeDocumentMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 持久化适配器：实现领域端口 {@link KnowledgeDocumentRepository}
 */
@Repository
public class KnowledgeDocumentRepositoryImpl implements KnowledgeDocumentRepository {

    private final KnowledgeDocumentMapper mapper;

    public KnowledgeDocumentRepositoryImpl(KnowledgeDocumentMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(KnowledgeDocument doc) {
        KnowledgeDocumentDO entity = toEntity(doc);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        mapper.insert(entity);
    }

    @Override
    public Optional<KnowledgeDocument> findByDocId(String docId) {
        KnowledgeDocumentDO entity = mapper.selectOne(
                new LambdaQueryWrapper<KnowledgeDocumentDO>()
                        .eq(KnowledgeDocumentDO::getDocId, docId)
                        .isNull(KnowledgeDocumentDO::getDeletedAt));
        return Optional.ofNullable(entity).map(this::toDomain);
    }

    @Override
    public List<KnowledgeDocument> findByProjectId(String projectId) {
        return mapper.selectList(
                new LambdaQueryWrapper<KnowledgeDocumentDO>()
                        .eq(KnowledgeDocumentDO::getProjectId, projectId)
                        .isNull(KnowledgeDocumentDO::getDeletedAt)
                        .orderByDesc(KnowledgeDocumentDO::getCreatedAt))
                .stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<KnowledgeDocument> findByScope(String scope) {
        return mapper.selectList(
                new LambdaQueryWrapper<KnowledgeDocumentDO>()
                        .eq(KnowledgeDocumentDO::getScope, scope)
                        .isNull(KnowledgeDocumentDO::getDeletedAt)
                        .orderByDesc(KnowledgeDocumentDO::getCreatedAt))
                .stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public List<KnowledgeDocument> findAll(int offset, int limit) {
        return mapper.selectList(
                new LambdaQueryWrapper<KnowledgeDocumentDO>()
                        .isNull(KnowledgeDocumentDO::getDeletedAt)
                        .orderByDesc(KnowledgeDocumentDO::getCreatedAt)
                        .last("LIMIT " + limit + " OFFSET " + offset))
                .stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Override
    public long countAll() {
        return mapper.selectCount(
                new LambdaQueryWrapper<KnowledgeDocumentDO>()
                        .isNull(KnowledgeDocumentDO::getDeletedAt));
    }

    @Override
    public void updateEmbeddingStatus(String docId, String status, String error) {
        mapper.update(null,
                new LambdaUpdateWrapper<KnowledgeDocumentDO>()
                        .eq(KnowledgeDocumentDO::getDocId, docId)
                        .set(KnowledgeDocumentDO::getEmbeddingStatus, status)
                        .set(KnowledgeDocumentDO::getEmbeddingError, error)
                        .set(KnowledgeDocumentDO::getUpdatedAt, LocalDateTime.now()));
    }

    @Override
    public void updateChunkCount(String docId, int chunkCount) {
        mapper.update(null,
                new LambdaUpdateWrapper<KnowledgeDocumentDO>()
                        .eq(KnowledgeDocumentDO::getDocId, docId)
                        .set(KnowledgeDocumentDO::getChunkCount, chunkCount)
                        .set(KnowledgeDocumentDO::getUpdatedAt, LocalDateTime.now()));
    }

    @Override
    public void softDelete(String docId) {
        mapper.update(null,
                new LambdaUpdateWrapper<KnowledgeDocumentDO>()
                        .eq(KnowledgeDocumentDO::getDocId, docId)
                        .set(KnowledgeDocumentDO::getDeletedAt, LocalDateTime.now()));
    }

    // ----------------------------------------------------------------
    // Mapping
    // ----------------------------------------------------------------

    private KnowledgeDocumentDO toEntity(KnowledgeDocument doc) {
        KnowledgeDocumentDO e = new KnowledgeDocumentDO();
        e.setDocId(doc.getDocId());
        e.setProjectId(doc.getProjectId());
        e.setScope(doc.getScope());
        e.setFileName(doc.getFileName());
        e.setSourceType(doc.getSourceType());
        e.setSourceUrl(doc.getSourceUrl());
        e.setDescription(doc.getDescription());
        e.setOriginalText(doc.getOriginalText());
        e.setCharCount(doc.getCharCount());
        e.setChunkCount(doc.getChunkCount());
        e.setEmbeddingModel(doc.getEmbeddingModel());
        e.setEmbeddingStatus(doc.getEmbeddingStatus());
        e.setEmbeddingError(doc.getEmbeddingError());
        e.setVectorCollection(doc.getVectorCollection());
        return e;
    }

    private KnowledgeDocument toDomain(KnowledgeDocumentDO e) {
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setDocId(e.getDocId());
        doc.setProjectId(e.getProjectId());
        doc.setScope(e.getScope());
        doc.setFileName(e.getFileName());
        doc.setSourceType(e.getSourceType());
        doc.setSourceUrl(e.getSourceUrl());
        doc.setDescription(e.getDescription());
        doc.setOriginalText(e.getOriginalText());
        doc.setCharCount(e.getCharCount() != null ? e.getCharCount() : 0);
        doc.setChunkCount(e.getChunkCount() != null ? e.getChunkCount() : 0);
        doc.setEmbeddingModel(e.getEmbeddingModel());
        doc.setEmbeddingStatus(e.getEmbeddingStatus());
        doc.setEmbeddingError(e.getEmbeddingError());
        doc.setVectorCollection(e.getVectorCollection());
        doc.setCreatedAt(e.getCreatedAt());
        return doc;
    }
}

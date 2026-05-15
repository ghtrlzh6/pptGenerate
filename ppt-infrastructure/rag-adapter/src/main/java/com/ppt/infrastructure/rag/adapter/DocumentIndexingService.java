package com.ppt.infrastructure.rag.adapter;

import com.ppt.domain.model.KnowledgeDocument;
import com.ppt.domain.port.DocumentIndexingPort;
import com.ppt.domain.port.KnowledgeDocumentRepository;
import com.ppt.infrastructure.persistence.dataobject.KnowledgeChunkDO;
import com.ppt.infrastructure.persistence.mapper.KnowledgeChunkMapper;
import com.ppt.infrastructure.rag.splitter.RecursiveCharacterTextSplitter;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.milvus.MilvusEmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 文档索引服务（RAG 入库）：分块 → Embedding → 写 Milvus → 写 knowledge_chunk → 更新文档状态。
 * <p>
 * 实现领域端口 {@link DocumentIndexingPort}。
 */
@Lazy
@Service
public class DocumentIndexingService implements DocumentIndexingPort {

    private static final Logger log = LoggerFactory.getLogger(DocumentIndexingService.class);

    private final KnowledgeDocumentRepository documentRepository;
    private final KnowledgeChunkMapper chunkMapper;
    private final RecursiveCharacterTextSplitter textSplitter;
    private final EmbeddingAdapter embeddingAdapter;
    private final MilvusEmbeddingStore milvusEmbeddingStore;

    public DocumentIndexingService(KnowledgeDocumentRepository documentRepository,
                                   KnowledgeChunkMapper chunkMapper,
                                   RecursiveCharacterTextSplitter textSplitter,
                                   EmbeddingAdapter embeddingAdapter,
                                   MilvusEmbeddingStore milvusEmbeddingStore) {
        this.documentRepository = documentRepository;
        this.chunkMapper = chunkMapper;
        this.textSplitter = textSplitter;
        this.embeddingAdapter = embeddingAdapter;
        this.milvusEmbeddingStore = milvusEmbeddingStore;
    }

    @Override
    public void indexDocument(String docId) {
        // 1. 加载文档
        KnowledgeDocument doc = documentRepository.findByDocId(docId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found: " + docId));

        log.info("[Indexing] Start indexing docId={}, fileName={}, chars={}",
                docId, doc.getFileName(), doc.getCharCount());

        try {
            // 2. 分块
            List<TextSegment> segments = textSplitter.split(doc.getOriginalText());
            log.info("[Indexing] Split into {} chunks, docId={}", segments.size(), docId);

            // 3. 逐块 Embedding + 写 Milvus + 写 DB
            int chunkIndex = 0;
            for (TextSegment segment : segments) {
                String chunkId = UUID.randomUUID().toString();
                String chunkText = segment.text();

                // 3a. Embedding
                float[] vector = embeddingAdapter.embed(chunkText);
                Embedding embedding = Embedding.from(vector);

                // 3b. 写入 Milvus（使用 chunkId 作为向量 id）
                milvusEmbeddingStore.add(chunkId, embedding);

                // 3c. 写入 knowledge_chunk 表
                KnowledgeChunkDO chunkDO = new KnowledgeChunkDO();
                chunkDO.setChunkId(chunkId);
                chunkDO.setDocId(docId);
                chunkDO.setProjectId(doc.getProjectId());
                chunkDO.setChunkIndex(chunkIndex);
                chunkDO.setChunkText(chunkText);
                chunkDO.setCharCount(chunkText.length());
                chunkDO.setVectorId(chunkId);
                chunkDO.setCreatedAt(LocalDateTime.now());
                chunkMapper.insert(chunkDO);

                chunkIndex++;
            }

            // 4. 更新文档状态：DONE，更新 chunkCount
            documentRepository.updateChunkCount(docId, chunkIndex);
            documentRepository.updateEmbeddingStatus(docId, "DONE", null);
            log.info("[Indexing] Completed docId={}, totalChunks={}", docId, chunkIndex);

        } catch (Exception e) {
            log.error("[Indexing] Failed docId={}: {}", docId, e.getMessage(), e);
            documentRepository.updateEmbeddingStatus(docId, "FAILED", e.getMessage());
            throw new RuntimeException("Document indexing failed: " + e.getMessage(), e);
        }
    }
}

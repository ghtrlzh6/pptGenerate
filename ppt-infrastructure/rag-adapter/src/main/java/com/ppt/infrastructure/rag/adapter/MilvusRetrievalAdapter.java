package com.ppt.infrastructure.rag.adapter;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ppt.domain.model.RetrievedChunk;
import com.ppt.domain.port.RetrievalPort;
import com.ppt.infrastructure.persistence.dataobject.KnowledgeChunkDO;
import com.ppt.infrastructure.persistence.dataobject.KnowledgeDocumentDO;
import com.ppt.infrastructure.persistence.mapper.KnowledgeChunkMapper;
import com.ppt.infrastructure.persistence.mapper.KnowledgeDocumentMapper;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.milvus.MilvusEmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Milvus 向量检索适配器：实现 {@link RetrievalPort}。
 *
 * <p>SINGLE_QUERY 策略：
 * <ol>
 *   <li>embed(query) — 使用 {@link EmbeddingAdapter} 生成查询向量</li>
 *   <li>Milvus top-K 检索 — 使用 {@link MilvusEmbeddingStore#findRelevant}</li>
 *   <li>按相似度阈值过滤，通过 chunkId 关联查询 MySQL，组装 {@link RetrievedChunk}</li>
 * </ol>
 */
@Lazy
@Component
public class MilvusRetrievalAdapter implements RetrievalPort {

    private static final Logger log = LoggerFactory.getLogger(MilvusRetrievalAdapter.class);

    private final EmbeddingAdapter embeddingAdapter;
    private final MilvusEmbeddingStore milvusEmbeddingStore;
    private final KnowledgeChunkMapper chunkMapper;
    private final KnowledgeDocumentMapper documentMapper;

    public MilvusRetrievalAdapter(EmbeddingAdapter embeddingAdapter,
                                   MilvusEmbeddingStore milvusEmbeddingStore,
                                   KnowledgeChunkMapper chunkMapper,
                                   KnowledgeDocumentMapper documentMapper) {
        this.embeddingAdapter = embeddingAdapter;
        this.milvusEmbeddingStore = milvusEmbeddingStore;
        this.chunkMapper = chunkMapper;
        this.documentMapper = documentMapper;
    }

    // ----------------------------------------------------------------
    // RetrievalPort — SINGLE_QUERY
    // ----------------------------------------------------------------

    @Override
    public List<RetrievedChunk> retrieveSingleQuery(String query, int topK, float similarityThreshold) {
        log.info("[Retrieval] SINGLE_QUERY query='{}' topK={} threshold={}", query, topK, similarityThreshold);
        long start = System.currentTimeMillis();

        // 1. Embed query
        float[] vector = embeddingAdapter.embed(query);
        Embedding queryEmbedding = Embedding.from(vector);

        // 2. Milvus top-K search
        List<EmbeddingMatch<TextSegment>> matches = milvusEmbeddingStore.findRelevant(queryEmbedding, topK);
        log.debug("[Retrieval] Milvus returned {} raw matches", matches.size());

        // 3. Filter, look up DB and assemble results
        List<RetrievedChunk> results = new ArrayList<>();
        for (EmbeddingMatch<TextSegment> match : matches) {
            if (match.score() < similarityThreshold) {
                continue;
            }
            String vectorId = match.embeddingId();

            KnowledgeChunkDO chunkDO = findChunkByVectorId(vectorId);
            if (chunkDO == null) {
                log.warn("[Retrieval] No DB record for vectorId={}", vectorId);
                continue;
            }

            String fileName = findDocFileName(chunkDO.getDocId());

            RetrievedChunk rc = new RetrievedChunk(
                    chunkDO.getChunkId(),
                    chunkDO.getChunkText(),
                    match.score(),
                    chunkDO.getDocId(),
                    fileName
            );
            results.add(rc);
        }

        long durationMs = System.currentTimeMillis() - start;
        log.info("[Retrieval] SINGLE_QUERY finished: returned {} chunks, durationMs={}", results.size(), durationMs);
        return results;
    }

    // ----------------------------------------------------------------
    // Private helpers
    // ----------------------------------------------------------------

    private KnowledgeChunkDO findChunkByVectorId(String vectorId) {
        LambdaQueryWrapper<KnowledgeChunkDO> q = new LambdaQueryWrapper<>();
        q.eq(KnowledgeChunkDO::getVectorId, vectorId).last("LIMIT 1");
        return chunkMapper.selectOne(q);
    }

    private String findDocFileName(String docId) {
        LambdaQueryWrapper<KnowledgeDocumentDO> q = new LambdaQueryWrapper<>();
        q.eq(KnowledgeDocumentDO::getDocId, docId).last("LIMIT 1");
        KnowledgeDocumentDO doc = documentMapper.selectOne(q);
        return doc != null ? doc.getFileName() : "unknown";
    }
}

package com.ppt.infrastructure.rag.adapter;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Embedding 适配器：封装 LangChain4j {@link EmbeddingModel}（使用 Qwen text-embedding-v3）。
 * <p>
 * 提供批量文本向量化，供 {@code DocumentIndexingService} 使用。
 */
@Lazy
@Component
public class EmbeddingAdapter {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingAdapter.class);

    private final EmbeddingModel embeddingModel;

    public EmbeddingAdapter(@Qualifier("qwenEmbeddingModel") EmbeddingModel embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    /**
     * 对单条文本生成 embedding 向量。
     *
     * @param text 输入文本
     * @return embedding 向量（float 数组）
     */
    public float[] embed(String text) {
        Response<Embedding> response = embeddingModel.embed(text);
        return response.content().vector();
    }

    /**
     * 批量对文本列表生成 embedding 向量。
     *
     * @param texts 输入文本列表
     * @return embedding 向量列表，与输入顺序对应
     */
    public List<float[]> embedAll(List<String> texts) {
        List<float[]> results = new ArrayList<>(texts.size());
        for (String text : texts) {
            try {
                results.add(embed(text));
            } catch (Exception e) {
                log.error("[Embedding] Failed to embed text (len={}): {}", text.length(), e.getMessage());
                throw new RuntimeException("Embedding failed: " + e.getMessage(), e);
            }
        }
        return results;
    }
}

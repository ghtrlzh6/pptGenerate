package com.ppt.infrastructure.rag.config;

import dev.langchain4j.store.embedding.milvus.MilvusEmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

/**
 * Milvus EmbeddingStore 配置。
 * <p>
 * 创建 {@link MilvusEmbeddingStore} Bean，用于文档索引（写入向量）和相似度检索。
 * 集合名称、向量维度等参数来自 application.yml 的 {@code milvus.*} 配置项。
 */
@Configuration
public class MilvusEmbeddingStoreConfig {

    private static final Logger log = LoggerFactory.getLogger(MilvusEmbeddingStoreConfig.class);

    @Bean
    @Lazy
    public MilvusEmbeddingStore milvusEmbeddingStore(
            @Value("${milvus.host:localhost}") String host,
            @Value("${milvus.port:19530}") int port,
            @Value("${milvus.global-collection:ppt_global_knowledge}") String collectionName,
            @Value("${milvus.vector-dimension:1536}") int dimension) {

        log.info("[Milvus] Connecting to {}:{}, collection={}, dim={}",
                host, port, collectionName, dimension);

        return MilvusEmbeddingStore.builder()
                .host(host)
                .port(port)
                .collectionName(collectionName)
                .dimension(dimension)
                .build();
    }
}

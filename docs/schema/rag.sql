-- ============================================================
-- rag.sql — RAG 知识库相关表（V2 Flyway 迁移）
-- 包含：knowledge_document / knowledge_chunk / retrieval_log
-- 向量数据存储于 Milvus，此处仅存元信息与映射关系
-- ============================================================

-- 知识文档表：记录上传或网络抓取的文档元信息
CREATE TABLE knowledge_document (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    doc_id              CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id          CHAR(36)        DEFAULT NULL COMMENT '关联项目（NULL 表示全局共享文档）',
    scope               VARCHAR(20)     NOT NULL DEFAULT 'GLOBAL' COMMENT 'GLOBAL | PROJECT',
    file_name           VARCHAR(500)    DEFAULT NULL COMMENT '上传文件名',
    source_type         VARCHAR(20)     NOT NULL COMMENT '来源类型：UPLOAD | WEB | MANUAL',
    source_url          VARCHAR(2000)   DEFAULT NULL COMMENT '网页来源 URL',
    description         TEXT            DEFAULT NULL COMMENT '文档描述',
    original_text       LONGTEXT        NOT NULL COMMENT '原始文本内容',
    char_count          INT             NOT NULL DEFAULT 0 COMMENT '原始文本字符数',
    chunk_count         INT             NOT NULL DEFAULT 0 COMMENT '切分后的 chunk 数量',
    embedding_model     VARCHAR(100)    NOT NULL COMMENT '向量化使用的 Embedding 模型',
    embedding_status    VARCHAR(20)     NOT NULL DEFAULT 'PENDING'
                        COMMENT 'Embedding 状态：PENDING | PROCESSING | DONE | FAILED',
    embedding_error     TEXT            DEFAULT NULL COMMENT '失败时的错误信息',
    vector_collection   VARCHAR(200)    DEFAULT NULL COMMENT 'Milvus 集合名称',
    created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                        ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at          DATETIME(3)     DEFAULT NULL COMMENT '软删除时间戳',
    PRIMARY KEY (id),
    UNIQUE KEY uk_doc_id (doc_id),
    KEY idx_project_id (project_id),
    KEY idx_scope (scope),
    KEY idx_embedding_status (embedding_status),
    KEY idx_source_type (source_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='RAG 知识文档表（向量在 Milvus，此表存元信息）';


-- 文档分块表：存储每个 chunk 的文本与 Milvus 向量 ID 的映射
-- 用于检索结果回溯（通过 chunkId 关联 Milvus 向量和原文）
CREATE TABLE knowledge_chunk (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    chunk_id        CHAR(36)    NOT NULL COMMENT 'UUID，同时作为 Milvus 向量的 id 字段',
    doc_id          CHAR(36)    NOT NULL COMMENT '关联文档 UUID',
    project_id      CHAR(36)    DEFAULT NULL COMMENT '冗余，便于按项目查询',
    chunk_index     INT         NOT NULL COMMENT '文档内 chunk 顺序索引（从 0 开始）',
    chunk_text      TEXT        NOT NULL COMMENT 'chunk 文本内容（512 tokens / 64 overlap）',
    char_count      INT         NOT NULL DEFAULT 0 COMMENT 'chunk 字符数',
    vector_id       VARCHAR(200) NOT NULL COMMENT 'Milvus 中对应的向量 ID（通常等于 chunk_id）',
    created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chunk_id (chunk_id),
    KEY idx_doc_id (doc_id),
    KEY idx_vector_id (vector_id),
    KEY idx_project_id (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='文档分块表（向量在 Milvus，此表存 chunk 文本及映射关系）';


-- 检索日志表：记录每次 RAG 检索操作，用于策略对比调优与审计
CREATE TABLE retrieval_log (
    id                      BIGINT          NOT NULL AUTO_INCREMENT,
    log_id                  CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id              CHAR(36)        NOT NULL,
    page_id                 CHAR(36)        NOT NULL COMMENT '触发检索的页面',
    retrieval_strategy      VARCHAR(50)     NOT NULL COMMENT 'SINGLE_QUERY | MULTI_QUERY | HYDE',
    original_query          TEXT            NOT NULL COMMENT '原始检索查询（页面标题+要点拼接）',
    rewritten_queries       JSON            DEFAULT NULL COMMENT 'LLM 改写后的查询列表（MULTI_QUERY/HYDE使用）',
    retrieved_chunk_ids     JSON            DEFAULT NULL COMMENT '检索到的 chunk_id 列表（RRF重排后）',
    top_k                   INT             NOT NULL DEFAULT 5 COMMENT '实际取 top-K 个 chunk',
    similarity_threshold    DECIMAL(4,3)    DEFAULT 0.700 COMMENT '相似度过滤阈值',
    web_search_used         TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否使用了网络搜索',
    web_search_results      JSON            DEFAULT NULL COMMENT '网络搜索结果摘要',
    duration_ms             INT             DEFAULT NULL COMMENT '检索总耗时（毫秒）',
    created_at              DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_log_id (log_id),
    KEY idx_project_id (project_id),
    KEY idx_page_id (page_id),
    KEY idx_retrieval_strategy (retrieval_strategy)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='RAG 检索操作日志表（支持策略A/B对比分析）';

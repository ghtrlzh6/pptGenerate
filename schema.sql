-- ============================================================
-- PPT大纲智能生成与内容补全系统 — 数据库结构定义
-- 数据库: MySQL 8.0
-- 字符集: utf8mb4 / utf8mb4_unicode_ci
-- 说明: 所有表使用 BIGINT AUTO_INCREMENT 作为物理主键，
--       CHAR(36) UUID 作为业务主键；软删除通过 deleted_at 实现
-- ============================================================

CREATE DATABASE IF NOT EXISTS ppt_outline_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE ppt_outline_db;


-- ============================================================
-- 一、项目与大纲核心表
-- ============================================================

-- 项目主表：每个 PPT 生成任务对应一个项目
CREATE TABLE ppt_project (
    id                  BIGINT          NOT NULL AUTO_INCREMENT COMMENT '物理主键',
    project_id          CHAR(36)        NOT NULL COMMENT 'UUID 业务主键',
    title               VARCHAR(255)    NOT NULL COMMENT '项目/PPT 标题',
    description         TEXT            COMMENT '项目描述',
    source_type         VARCHAR(20)     NOT NULL COMMENT '输入类型：TOPIC（简短主题）| DOCUMENT（长文档）',
    source_text         LONGTEXT        NOT NULL COMMENT '原始输入文本（主题短语或完整文档）',
    status              VARCHAR(30)     NOT NULL DEFAULT 'PENDING'
                        COMMENT '项目状态：PENDING | OUTLINE_GENERATED | CONTENT_ENRICHED | EVALUATED | EXPORTED',
    target_page_count   INT             DEFAULT NULL COMMENT '期望生成的幻灯片总页数（可选）',
    target_audience     VARCHAR(255)    DEFAULT NULL COMMENT '目标受众描述（可选）',
    language            VARCHAR(10)     NOT NULL DEFAULT 'ZH' COMMENT '语言：ZH | EN',
    prompt_strategy     VARCHAR(30)     NOT NULL DEFAULT 'COT'
                        COMMENT 'Prompt策略：COT（思维链）| FEW_SHOT（少样本）| COT_FEW_SHOT（混合）',
    model_provider      VARCHAR(30)     NOT NULL DEFAULT 'DEEPSEEK'
                        COMMENT 'LLM提供商：QWEN | GLM | DEEPSEEK',
    model_id            VARCHAR(100)    NOT NULL COMMENT '具体模型版本，如 deepseek-chat',
    model_temperature   DECIMAL(3,2)    NOT NULL DEFAULT 0.70 COMMENT 'LLM temperature 参数',
    model_top_p         DECIMAL(3,2)    NOT NULL DEFAULT 0.90 COMMENT 'LLM top_p 参数',
    created_by          VARCHAR(100)    DEFAULT NULL COMMENT '创建用户标识',
    created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                        ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at          DATETIME(3)     DEFAULT NULL COMMENT '软删除时间戳，非空则视为已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_project_id (project_id),
    KEY idx_status (status),
    KEY idx_created_at (created_at),
    KEY idx_deleted_at (deleted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='PPT 大纲生成项目主表';


-- 章节表：一个项目包含多个章节（3-10 章）
CREATE TABLE ppt_chapter (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    chapter_id      CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id      CHAR(36)        NOT NULL COMMENT '关联项目 UUID',
    chapter_order   INT             NOT NULL DEFAULT 0 COMMENT '章节顺序（从 1 开始）',
    title           VARCHAR(500)    NOT NULL COMMENT '章节标题',
    speaker_notes   TEXT            DEFAULT NULL COMMENT '章节级演讲者备注',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chapter_id (chapter_id),
    KEY idx_project_id (project_id),
    KEY idx_project_order (project_id, chapter_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='PPT 章节表（大纲第二层）';


-- 页面表：一个章节包含多页幻灯片（1-8 页）
CREATE TABLE ppt_page (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    page_id         CHAR(36)        NOT NULL COMMENT 'UUID',
    chapter_id      CHAR(36)        NOT NULL COMMENT '关联章节 UUID',
    project_id      CHAR(36)        NOT NULL COMMENT '关联项目 UUID（冗余，便于查询）',
    page_order      INT             NOT NULL DEFAULT 0 COMMENT '章节内页面顺序（从 1 开始）',
    headline        VARCHAR(500)    NOT NULL COMMENT '页面标题（幻灯片大标题）',
    key_points      JSON            NOT NULL COMMENT '要点列表，JSON 字符串数组，最多 6 条',
    speaker_notes   TEXT            DEFAULT NULL COMMENT '演讲者备注',
    content_status  VARCHAR(20)     NOT NULL DEFAULT 'PENDING'
                    COMMENT '内容补全状态：PENDING | RETRIEVING | ENRICHED | FAILED',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_page_id (page_id),
    KEY idx_chapter_id (chapter_id),
    KEY idx_project_id (project_id),
    KEY idx_content_status (content_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='PPT 页面表（幻灯片，大纲第三层）';


-- 页面内容表：存储 RAG 补全后的富内容（与 ppt_page 1:1，分离避免宽表）
CREATE TABLE ppt_page_content (
    id                      BIGINT      NOT NULL AUTO_INCREMENT,
    page_id                 CHAR(36)    NOT NULL COMMENT '关联页面 UUID（唯一）',
    project_id              CHAR(36)    NOT NULL,
    enriched_text           LONGTEXT    DEFAULT NULL COMMENT 'RAG 浓缩后的页面文字内容',
    retrieval_queries       JSON        DEFAULT NULL COMMENT '实际使用的检索查询列表，JSON 字符串数组',
    source_citations        JSON        DEFAULT NULL
                            COMMENT '引用来源列表，格式：[{title, url, snippet, relevanceScore}]',
    token_count             INT         DEFAULT 0 COMMENT '补全文本的 Token 数量',
    condensation_model      VARCHAR(100) DEFAULT NULL COMMENT '执行浓缩的 LLM 模型 ID',
    condensation_strategy   VARCHAR(50)  DEFAULT NULL COMMENT '使用的检索策略：SINGLE_QUERY | MULTI_QUERY | HYDE',
    version                 INT         NOT NULL DEFAULT 1 COMMENT '重新补全时版本号递增',
    created_at              DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                            ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_page_id (page_id),
    KEY idx_project_id (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='PPT 页面 RAG 补全内容表';


-- ============================================================
-- 二、知识库与 RAG 相关表
-- ============================================================

-- 知识文档表：记录上传或网络抓取的文档元信息
CREATE TABLE knowledge_document (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    doc_id              CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id          CHAR(36)        DEFAULT NULL COMMENT '关联项目（NULL 表示全局共享文档）',
    file_name           VARCHAR(500)    DEFAULT NULL COMMENT '上传文件名',
    source_type         VARCHAR(20)     NOT NULL COMMENT '来源类型：UPLOAD | WEB | MANUAL',
    source_url          VARCHAR(2000)   DEFAULT NULL COMMENT '网页来源 URL',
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
    deleted_at          DATETIME(3)     DEFAULT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_doc_id (doc_id),
    KEY idx_project_id (project_id),
    KEY idx_embedding_status (embedding_status),
    KEY idx_source_type (source_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='RAG 知识文档表（向量在 Milvus，此表存元信息）';


-- 文档分块表：存储每个 chunk 的文本与 Milvus 向量 ID 的映射
CREATE TABLE knowledge_chunk (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    chunk_id        CHAR(36)    NOT NULL COMMENT 'UUID',
    doc_id          CHAR(36)    NOT NULL COMMENT '关联文档 UUID',
    project_id      CHAR(36)    DEFAULT NULL,
    chunk_index     INT         NOT NULL COMMENT '文档内 chunk 顺序索引（从 0 开始）',
    chunk_text      TEXT        NOT NULL COMMENT 'chunk 文本内容',
    char_count      INT         NOT NULL DEFAULT 0,
    vector_id       VARCHAR(200) NOT NULL COMMENT 'Milvus 中对应的向量 ID',
    created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chunk_id (chunk_id),
    KEY idx_doc_id (doc_id),
    KEY idx_vector_id (vector_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='文档分块表（向量在 Milvus，此表存 chunk 文本及映射关系）';


-- 检索日志表：记录每次 RAG 检索操作，用于调优与审计
CREATE TABLE retrieval_log (
    id                      BIGINT          NOT NULL AUTO_INCREMENT,
    log_id                  CHAR(36)        NOT NULL,
    project_id              CHAR(36)        NOT NULL,
    page_id                 CHAR(36)        NOT NULL COMMENT '触发检索的页面',
    retrieval_strategy      VARCHAR(50)     NOT NULL COMMENT 'SINGLE_QUERY | MULTI_QUERY | HYDE',
    original_query          TEXT            NOT NULL COMMENT '原始检索查询（页面标题+要点）',
    rewritten_queries       JSON            DEFAULT NULL COMMENT 'LLM 改写后的查询列表',
    retrieved_chunk_ids     JSON            DEFAULT NULL COMMENT '检索到的 chunk_id 列表',
    top_k                   INT             NOT NULL DEFAULT 5 COMMENT '取 top-K 个 chunk',
    similarity_threshold    DECIMAL(4,3)    DEFAULT 0.700 COMMENT '相似度过滤阈值',
    duration_ms             INT             DEFAULT NULL COMMENT '检索耗时（毫秒）',
    web_search_used         TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否使用了网络搜索',
    created_at              DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_log_id (log_id),
    KEY idx_project_id (project_id),
    KEY idx_page_id (page_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='RAG 检索操作日志表';


-- ============================================================
-- 三、LLM 生成历史与 Prompt 模板表
-- ============================================================

-- 生成历史表：记录所有 LLM 调用，支持复现与对比分析
CREATE TABLE generation_history (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    gen_id          CHAR(36)        NOT NULL,
    project_id      CHAR(36)        NOT NULL,
    gen_type        VARCHAR(30)     NOT NULL
                    COMMENT '生成类型：OUTLINE | CHAPTER | PAGE_CONTENT | QUERY_REWRITE | CONDENSATION',
    target_id       CHAR(36)        DEFAULT NULL COMMENT '目标实体 ID（chapter_id 或 page_id）',
    model_provider  VARCHAR(30)     NOT NULL,
    model_id        VARCHAR(100)    NOT NULL,
    prompt_strategy VARCHAR(30)     NOT NULL,
    system_prompt   LONGTEXT        NOT NULL COMMENT '实际发送的 system prompt',
    user_prompt     LONGTEXT        NOT NULL COMMENT '实际发送的 user prompt',
    raw_response    LONGTEXT        NOT NULL COMMENT 'LLM 原始返回内容',
    parsed_success  TINYINT(1)      NOT NULL DEFAULT 1 COMMENT 'JSON 解析是否成功',
    parse_error     TEXT            DEFAULT NULL COMMENT '解析失败时的错误信息',
    input_tokens    INT             DEFAULT 0 COMMENT '输入 Token 数',
    output_tokens   INT             DEFAULT 0 COMMENT '输出 Token 数',
    duration_ms     INT             DEFAULT NULL COMMENT 'LLM 调用总耗时（毫秒）',
    temperature     DECIMAL(3,2)    NOT NULL,
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_gen_id (gen_id),
    KEY idx_project_id (project_id),
    KEY idx_gen_type (gen_type),
    KEY idx_model (model_provider, model_id),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='LLM 生成历史记录表（所有调用完整日志）';


-- Prompt 模板表：版本化管理不同策略和语言的 Prompt 模板
CREATE TABLE prompt_template (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    template_id         CHAR(36)        NOT NULL,
    template_name       VARCHAR(200)    NOT NULL COMMENT '模板名称标识',
    gen_type            VARCHAR(30)     NOT NULL COMMENT '用途类型，同 generation_history.gen_type',
    prompt_strategy     VARCHAR(30)     NOT NULL COMMENT 'COT | FEW_SHOT | COT_FEW_SHOT',
    language            VARCHAR(10)     NOT NULL DEFAULT 'ZH',
    system_template     LONGTEXT        NOT NULL COMMENT 'FreeMarker 模板格式的 system prompt',
    user_template       LONGTEXT        NOT NULL COMMENT 'FreeMarker 模板格式的 user prompt',
    few_shot_examples   JSON            DEFAULT NULL
                        COMMENT '少样本示例列表，格式：[{input: "...", output: "...（JSON大纲）"}]',
    is_active           TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否启用',
    version             INT             NOT NULL DEFAULT 1 COMMENT '版本号',
    created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_template_id (template_id),
    UNIQUE KEY uk_name_strategy_lang (template_name, prompt_strategy, language),
    KEY idx_gen_type (gen_type),
    KEY idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Prompt 模板表（FreeMarker 模板 + Few-Shot 示例）';


-- ============================================================
-- 四、评估系统表
-- ============================================================

-- 评估报告主表：每次评估生成一份报告
CREATE TABLE evaluation_report (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    report_id       CHAR(36)        NOT NULL,
    project_id      CHAR(36)        NOT NULL,
    outline_score   DECIMAL(5,2)    DEFAULT NULL COMMENT '大纲结构综合得分（0-100）',
    content_score   DECIMAL(5,2)    DEFAULT NULL COMMENT '内容质量综合得分（0-100）',
    overall_score   DECIMAL(5,2)    DEFAULT NULL COMMENT '加权总分（0-100）',
    llm_judge_used  TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否使用 LLM Judge',
    metrics_config  JSON            NOT NULL COMMENT '本次评估启用的指标配置',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_report_id (report_id),
    KEY idx_project_id (project_id),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='评估报告主表';


-- 评估指标明细表：每个指标每个粒度一行，支持项目/章节/页面三级粒度
CREATE TABLE evaluation_metric_score (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    score_id        CHAR(36)        NOT NULL,
    report_id       CHAR(36)        NOT NULL,
    project_id      CHAR(36)        NOT NULL,
    scope           VARCHAR(20)     NOT NULL COMMENT '评估粒度：PROJECT | CHAPTER | PAGE',
    scope_id        CHAR(36)        DEFAULT NULL COMMENT '对应的 chapter_id 或 page_id',
    metric_name     VARCHAR(100)    NOT NULL
                    COMMENT '指标名：STRUCTURAL_RATIONALITY | INFO_DENSITY | FACTUAL_ACCURACY | KEYWORD_COVERAGE | COHERENCE | NARRATIVE_FLOW',
    score           DECIMAL(5,2)    NOT NULL COMMENT '该指标得分',
    max_score       DECIMAL(5,2)    NOT NULL DEFAULT 100.00,
    explanation     TEXT            DEFAULT NULL COMMENT 'LLM Judge 理由说明 或 算法说明',
    raw_data        JSON            DEFAULT NULL COMMENT '评分中间数据（调试用）',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_score_id (score_id),
    KEY idx_report_id (report_id),
    KEY idx_metric_name (metric_name),
    KEY idx_scope_id (scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='评估指标明细得分表（支持三级粒度）';


-- 模型对比表：记录不同模型/策略生成结果的横向对比
CREATE TABLE model_comparison (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    comparison_id   CHAR(36)        NOT NULL,
    project_id      CHAR(36)        NOT NULL,
    comparison_type VARCHAR(30)     NOT NULL
                    COMMENT '对比类型：OUTLINE_MODEL | OUTLINE_STRATEGY | CONTENT_RETRIEVAL',
    variants        JSON            NOT NULL
                    COMMENT '各变体数据，格式：[{modelProvider, modelId, strategy, outlineJson, reportId, score}]',
    winner          VARCHAR(200)    DEFAULT NULL COMMENT '最优变体标识',
    analyst_notes   TEXT            DEFAULT NULL COMMENT '研究分析说明',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_comparison_id (comparison_id),
    KEY idx_project_id (project_id),
    KEY idx_comparison_type (comparison_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='多模型/多策略横向对比记录表';


-- ============================================================
-- 五、系统异步任务表
-- ============================================================

-- 异步任务表：追踪后台长任务进度（内容补全、文档索引、批量评估）
CREATE TABLE async_job (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    job_id          CHAR(36)        NOT NULL,
    project_id      CHAR(36)        DEFAULT NULL,
    job_type        VARCHAR(50)     NOT NULL
                    COMMENT '任务类型：OUTLINE_GENERATE | CONTENT_ENRICH | DOC_INDEX | EVALUATE | BENCHMARK',
    status          VARCHAR(20)     NOT NULL DEFAULT 'QUEUED'
                    COMMENT '任务状态：QUEUED | RUNNING | COMPLETED | FAILED | CANCELLED',
    progress_pct    INT             NOT NULL DEFAULT 0 COMMENT '进度百分比 0-100',
    progress_detail TEXT            DEFAULT NULL COMMENT '当前步骤描述',
    result_ref      VARCHAR(500)    DEFAULT NULL COMMENT '完成后结果实体 ID',
    error_message   TEXT            DEFAULT NULL COMMENT '失败时错误信息',
    started_at      DATETIME(3)     DEFAULT NULL,
    completed_at    DATETIME(3)     DEFAULT NULL,
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_id (job_id),
    KEY idx_project_id (project_id),
    KEY idx_status (status),
    KEY idx_job_type (job_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='异步后台任务追踪表';


-- ============================================================
-- 初始化数据：预置 Prompt 模板（可通过管理接口修改）
-- ============================================================

INSERT INTO prompt_template (template_id, template_name, gen_type, prompt_strategy, language, system_template, user_template, few_shot_examples, is_active, version)
VALUES (
    UUID(),
    'outline_cot_zh',
    'OUTLINE',
    'COT',
    'ZH',
    '你是一个专业的PPT大纲设计师。请严格按照以下JSON Schema输出结构化大纲，不要输出任何额外内容。\n\n## JSON Schema\n```json\n{"type":"object","required":["title","chapters"],"properties":{"title":{"type":"string"},"chapters":{"type":"array","minItems":3,"maxItems":10,"items":{"type":"object","required":["title","pages"],"properties":{"title":{"type":"string"},"speakerNotes":{"type":"string"},"pages":{"type":"array","minItems":1,"maxItems":8,"items":{"type":"object","required":["headline","keyPoints"],"properties":{"headline":{"type":"string"},"keyPoints":{"type":"array","maxItems":6,"items":{"type":"string"}},"speakerNotes":{"type":"string"}}}}}}}}}\n```\n\n## 思维链推理步骤\n请在生成前按以下步骤思考（思考过程可写在JSON之前）：\n1. 识别主题域和核心概念\n2. 归纳 3-7 个主要章节（遵循总-分-总或问题-分析-解决结构）\n3. 每章细化 2-5 页幻灯片\n4. 每页提炼 3-6 个核心要点（简洁，不超过15字/条）',
    '请为以下主题生成结构化PPT大纲：\n\n主题：${sourceText}\n目标受众：${targetAudience}\n期望页数：约 ${targetPageCount} 页\n\n请先进行思维链推理，然后输出符合Schema的JSON大纲。',
    NULL,
    1,
    1
);

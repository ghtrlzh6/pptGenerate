-- ============================================================
-- core.sql — 核心业务表（V1 Flyway 迁移）
-- 包含：ppt_project / ppt_chapter / ppt_page / ppt_page_content
-- 数据库: MySQL 8.0 | 字符集: utf8mb4_unicode_ci
-- 说明: BIGINT AUTO_INCREMENT 物理主键 + CHAR(36) UUID 业务主键
--       软删除通过 deleted_at 实现
-- ============================================================

-- 项目主表：每个 PPT 生成任务对应一个项目
CREATE TABLE ppt_project (
    id                  BIGINT          NOT NULL AUTO_INCREMENT COMMENT '物理主键',
    project_id          CHAR(36)        NOT NULL COMMENT 'UUID 业务主键',
    title               VARCHAR(255)    NOT NULL COMMENT '项目/PPT 标题',
    description         TEXT            COMMENT '项目描述',
    source_type         VARCHAR(20)     NOT NULL COMMENT '输入类型：TOPIC | DOCUMENT',
    source_text         LONGTEXT        NOT NULL COMMENT '原始输入文本（主题短语或完整文档）',
    status              VARCHAR(30)     NOT NULL DEFAULT 'CREATED'
                        COMMENT '状态：CREATED | OUTLINE_GENERATING | OUTLINE_DONE | CONTENT_ENRICHING | CONTENT_DONE | EVALUATING | EVALUATED | FAILED',
    target_page_count   INT             DEFAULT 15 COMMENT '期望生成的幻灯片总页数',
    target_audience     VARCHAR(255)    DEFAULT NULL COMMENT '目标受众描述',
    language            VARCHAR(10)     NOT NULL DEFAULT 'ZH' COMMENT '语言：ZH | EN',
    prompt_strategy     VARCHAR(30)     NOT NULL DEFAULT 'COT'
                        COMMENT 'Prompt策略：COT | FEW_SHOT | COT_FEW_SHOT',
    model_provider      VARCHAR(30)     NOT NULL DEFAULT 'DEEPSEEK'
                        COMMENT 'LLM提供商：QWEN | GLM | DEEPSEEK',
    model_id            VARCHAR(100)    NOT NULL COMMENT '具体模型版本，如 deepseek-chat',
    model_temperature   DECIMAL(3,2)    NOT NULL DEFAULT 0.70 COMMENT 'LLM temperature 参数',
    model_top_p         DECIMAL(3,2)    NOT NULL DEFAULT 0.90 COMMENT 'LLM top_p 参数',
    created_by          VARCHAR(100)    DEFAULT NULL COMMENT '创建用户标识',
    created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                        ON UPDATE CURRENT_TIMESTAMP(3),
    deleted_at          DATETIME(3)     DEFAULT NULL COMMENT '软删除时间戳',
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
    title           VARCHAR(500)    NOT NULL COMMENT '章节标题（≤30字）',
    speaker_notes   TEXT            DEFAULT NULL COMMENT '章节级演讲者备注（≤100字）',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                    ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_chapter_id (chapter_id),
    KEY idx_project_id (project_id),
    KEY idx_project_order (project_id, chapter_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='PPT 章节表（大纲第二层，每项目3-10章）';


-- 页面表：一个章节包含多页幻灯片（1-8 页）
CREATE TABLE ppt_page (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    page_id         CHAR(36)        NOT NULL COMMENT 'UUID',
    chapter_id      CHAR(36)        NOT NULL COMMENT '关联章节 UUID',
    project_id      CHAR(36)        NOT NULL COMMENT '关联项目 UUID（冗余，便于查询）',
    page_order      INT             NOT NULL DEFAULT 0 COMMENT '章节内页面顺序（从 1 开始）',
    headline        VARCHAR(500)    NOT NULL COMMENT '页面标题（幻灯片大标题，≤15字）',
    key_points      JSON            NOT NULL COMMENT '要点列表，JSON字符串数组，最多6条，每条≤60字',
    speaker_notes   TEXT            DEFAULT NULL COMMENT '页面级演讲者备注',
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
  COMMENT='PPT 页面表（幻灯片，大纲第三层，每章1-8页）';


-- 页面内容表：存储 RAG 补全后的富内容（与 ppt_page 1:1，分离避免宽表）
CREATE TABLE ppt_page_content (
    id                      BIGINT      NOT NULL AUTO_INCREMENT,
    page_id                 CHAR(36)    NOT NULL COMMENT '关联页面 UUID（唯一）',
    project_id              CHAR(36)    NOT NULL,
    enriched_text           LONGTEXT    DEFAULT NULL COMMENT 'RAG 浓缩后的页面扩写文本（200-350字）',
    key_points_enriched     JSON        DEFAULT NULL
                            COMMENT '各要点扩写详情，格式：[{original, expanded}]',
    retrieval_queries       JSON        DEFAULT NULL COMMENT '实际使用的检索查询列表',
    source_citations        JSON        DEFAULT NULL
                            COMMENT '引用来源列表，格式：[{index, source, chunkId, relevance}]',
    token_count             INT         DEFAULT 0 COMMENT '补全文本的 Token 数量',
    condensation_model      VARCHAR(100) DEFAULT NULL COMMENT '执行浓缩的 LLM 模型 ID',
    condensation_strategy   VARCHAR(50)  DEFAULT NULL COMMENT '检索策略：SINGLE_QUERY | MULTI_QUERY | HYDE',
    version                 INT         NOT NULL DEFAULT 1 COMMENT '重新补全时版本号递增',
    created_at              DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at              DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                            ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_page_id (page_id),
    KEY idx_project_id (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='PPT 页面 RAG 补全内容表（与ppt_page 1:1）';

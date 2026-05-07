-- ============================================================
-- eval-job.sql — 评估系统与异步任务表（V4 Flyway 迁移）
-- 包含：evaluation_report / evaluation_metric_score /
--       model_comparison / async_job
-- ============================================================

-- 评估报告主表：每次评估生成一份报告
CREATE TABLE evaluation_report (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    report_id       CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id      CHAR(36)        NOT NULL,
    outline_score   DECIMAL(5,2)    DEFAULT NULL COMMENT '大纲结构综合得分（0-100）',
    content_score   DECIMAL(5,2)    DEFAULT NULL COMMENT '内容质量综合得分（0-100）',
    overall_score   DECIMAL(5,2)    DEFAULT NULL COMMENT '加权总分（0-100）',
    llm_judge_used  TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否使用 LLM Judge',
    llm_judge_model VARCHAR(100)    DEFAULT NULL COMMENT '使用的 LLM Judge 模型',
    metrics_config  JSON            NOT NULL
                    COMMENT '本次评估启用的指标及权重配置，格式：{metricName: weight}',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_report_id (report_id),
    KEY idx_project_id (project_id),
    KEY idx_overall_score (overall_score),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='评估报告主表（每次评估一条）';


-- 评估指标明细表：每个指标每个粒度一行，支持项目/章节/页面三级粒度
CREATE TABLE evaluation_metric_score (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    score_id        CHAR(36)        NOT NULL COMMENT 'UUID',
    report_id       CHAR(36)        NOT NULL COMMENT '关联评估报告',
    project_id      CHAR(36)        NOT NULL,
    scope           VARCHAR(20)     NOT NULL COMMENT '评估粒度：PROJECT | CHAPTER | PAGE',
    scope_id        CHAR(36)        DEFAULT NULL COMMENT '对应的 chapter_id 或 page_id（PROJECT粒度时为NULL）',
    metric_name     VARCHAR(100)    NOT NULL
                    COMMENT '指标名：STRUCTURAL_RATIONALITY | INFO_DENSITY | FACTUAL_ACCURACY | KEYWORD_COVERAGE | COHERENCE | NARRATIVE_FLOW',
    score           DECIMAL(5,2)    NOT NULL COMMENT '该指标得分（0-100）',
    max_score       DECIMAL(5,2)    NOT NULL DEFAULT 100.00 COMMENT '满分值',
    weight          DECIMAL(4,3)    DEFAULT NULL COMMENT '该指标权重（0-1）',
    explanation     TEXT            DEFAULT NULL COMMENT 'LLM Judge 理由说明 或 算法计算说明',
    raw_data        JSON            DEFAULT NULL COMMENT '评分中间数据（调试用，如TF-IDF向量、cosine值等）',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_score_id (score_id),
    KEY idx_report_id (report_id),
    KEY idx_project_id (project_id),
    KEY idx_metric_name (metric_name),
    KEY idx_scope_id (scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='评估指标明细得分表（支持PROJECT/CHAPTER/PAGE三级粒度）';


-- 模型对比表：记录不同模型/策略/检索策略生成结果的横向对比
-- 对应研究实验数据，支持论文分析
CREATE TABLE model_comparison (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    comparison_id   CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id      CHAR(36)        NOT NULL,
    comparison_type VARCHAR(30)     NOT NULL
                    COMMENT '对比类型：OUTLINE_MODEL（模型对比）| OUTLINE_STRATEGY（策略对比）| CONTENT_RETRIEVAL（检索策略对比）',
    variants        JSON            NOT NULL
                    COMMENT '各变体数据，格式：[{modelProvider, modelId, strategy, outlineJson, reportId, overallScore, durationMs}]',
    winner          VARCHAR(200)    DEFAULT NULL COMMENT '最优变体标识（如 DEEPSEEK_COT）',
    analyst_notes   TEXT            DEFAULT NULL COMMENT '研究分析说明（实验结论）',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_comparison_id (comparison_id),
    KEY idx_project_id (project_id),
    KEY idx_comparison_type (comparison_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='多模型/多策略横向对比记录表（研究实验数据）';


-- 异步任务表：追踪后台长任务进度（内容补全、文档索引、批量评估）
-- Redis 同步缓存：job:{jobId}:progress (Hash, TTL 1h)
CREATE TABLE async_job (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    job_id          CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id      CHAR(36)        DEFAULT NULL COMMENT '关联项目（批量任务可为NULL）',
    job_type        VARCHAR(50)     NOT NULL
                    COMMENT '任务类型：OUTLINE_GENERATE | CONTENT_ENRICH | DOC_INDEX | EVALUATE | BENCHMARK | COMPARE',
    status          VARCHAR(20)     NOT NULL DEFAULT 'QUEUED'
                    COMMENT '任务状态：QUEUED | RUNNING | COMPLETED | FAILED | CANCELLED',
    progress_pct    INT             NOT NULL DEFAULT 0 COMMENT '进度百分比 0-100',
    progress_detail TEXT            DEFAULT NULL COMMENT '当前步骤描述（如"正在处理第9/15页"）',
    total_items     INT             DEFAULT NULL COMMENT '总处理条目数（如页面数、文档数）',
    completed_items INT             DEFAULT NULL COMMENT '已完成条目数',
    failed_items    INT             DEFAULT 0 COMMENT '失败条目数',
    result_ref      VARCHAR(500)    DEFAULT NULL COMMENT '完成后结果实体 ID（如 outline_id、report_id）',
    error_message   TEXT            DEFAULT NULL COMMENT '失败时错误信息',
    started_at      DATETIME(3)     DEFAULT NULL COMMENT '实际开始处理时间',
    completed_at    DATETIME(3)     DEFAULT NULL COMMENT '完成/失败时间',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_id (job_id),
    KEY idx_project_id (project_id),
    KEY idx_status (status),
    KEY idx_job_type (job_type),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='异步后台任务追踪表（进度同步到 Redis job:{jobId}:progress）';

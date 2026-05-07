-- ============================================================
-- llm-history.sql — LLM 生成历史与 Prompt 模板表（V3 Flyway 迁移）
-- 包含：generation_history / prompt_template
-- ============================================================

-- 生成历史表：记录所有 LLM 调用，支持复现、对比与实验分析
CREATE TABLE generation_history (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    gen_id          CHAR(36)        NOT NULL COMMENT 'UUID',
    project_id      CHAR(36)        NOT NULL,
    gen_type        VARCHAR(30)     NOT NULL
                    COMMENT '生成类型：OUTLINE | CHAPTER | PAGE_CONTENT | QUERY_REWRITE | CONDENSATION | HYDE',
    target_id       CHAR(36)        DEFAULT NULL COMMENT '目标实体 ID（chapter_id 或 page_id）',
    model_provider  VARCHAR(30)     NOT NULL COMMENT 'DEEPSEEK | QWEN | GLM',
    model_id        VARCHAR(100)    NOT NULL COMMENT '具体模型版本',
    prompt_strategy VARCHAR(30)     NOT NULL COMMENT 'COT | FEW_SHOT | COT_FEW_SHOT',
    system_prompt   LONGTEXT        NOT NULL COMMENT '实际发送的 system prompt（FreeMarker渲染后）',
    user_prompt     LONGTEXT        NOT NULL COMMENT '实际发送的 user prompt（FreeMarker渲染后）',
    raw_response    LONGTEXT        NOT NULL COMMENT 'LLM 原始返回内容',
    parsed_success  TINYINT(1)      NOT NULL DEFAULT 1 COMMENT 'JSON 解析是否成功',
    parse_error     TEXT            DEFAULT NULL COMMENT '解析失败时的错误信息',
    retry_count     INT             NOT NULL DEFAULT 0 COMMENT '重试次数（最多2次）',
    input_tokens    INT             DEFAULT 0 COMMENT '输入 Token 数',
    output_tokens   INT             DEFAULT 0 COMMENT '输出 Token 数',
    duration_ms     INT             DEFAULT NULL COMMENT 'LLM 调用总耗时（毫秒）',
    temperature     DECIMAL(3,2)    NOT NULL DEFAULT 0.70,
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_gen_id (gen_id),
    KEY idx_project_id (project_id),
    KEY idx_gen_type (gen_type),
    KEY idx_model (model_provider, model_id),
    KEY idx_prompt_strategy (prompt_strategy),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='LLM 生成历史记录表（所有调用完整日志，支持实验复现）';


-- Prompt 模板表：版本化管理不同策略和语言的 Prompt 模板
-- Redis缓存Key格式：prompt:template:{gen_type}:{prompt_strategy}:{language}
CREATE TABLE prompt_template (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    template_id         CHAR(36)        NOT NULL COMMENT 'UUID',
    template_name       VARCHAR(200)    NOT NULL COMMENT '模板名称标识，如 outline_cot_zh',
    gen_type            VARCHAR(30)     NOT NULL COMMENT 'OUTLINE | CONTENT | QUERY_REWRITE | CONDENSATION | EVAL_JUDGE',
    prompt_strategy     VARCHAR(30)     NOT NULL COMMENT 'COT | FEW_SHOT | COT_FEW_SHOT | SINGLE | HYDE | FACTUAL_ACCURACY | NARRATIVE_FLOW',
    language            VARCHAR(10)     NOT NULL DEFAULT 'ZH' COMMENT 'ZH | EN',
    system_template     LONGTEXT        NOT NULL COMMENT 'FreeMarker 格式的 system prompt 模板',
    user_template       LONGTEXT        NOT NULL COMMENT 'FreeMarker 格式的 user prompt 模板',
    few_shot_examples   JSON            DEFAULT NULL
                        COMMENT '少样本示例列表，格式：[{input: "...", reasoning: "...(可选)", output: "...（JSON大纲）"}]',
    template_variables  JSON            DEFAULT NULL
                        COMMENT '模板变量说明，格式：[{name, type, description, required}]',
    is_active           TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否启用',
    version             INT             NOT NULL DEFAULT 1 COMMENT '版本号，修改时递增',
    created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
                        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_template_id (template_id),
    UNIQUE KEY uk_name_strategy_lang (template_name, prompt_strategy, language),
    KEY idx_gen_type_strategy (gen_type, prompt_strategy),
    KEY idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='Prompt 模板表（FreeMarker模板 + Few-Shot示例，见 docs/prompts/ 目录）';


-- ============================================================
-- 初始化数据：预置 COT 策略中文大纲生成模板
-- 完整Prompt内容见 docs/prompts/outline.md
-- ============================================================
INSERT INTO prompt_template (
    template_id, template_name, gen_type, prompt_strategy, language,
    system_template, user_template, few_shot_examples, template_variables, is_active, version
) VALUES (
    UUID(),
    'outline_cot_zh',
    'OUTLINE',
    'COT',
    'ZH',
    '你是一位资深 PPT 叙事设计专家，擅长将复杂主题转化为清晰、有说服力的结构化演示大纲。\n\n【输出格式要求】\n- 必须严格输出合法 JSON，禁止输出任何解释性文字、markdown代码块标记\n- 章节数：3-10 个；每章页数：1-8 页；每页要点：1-6 条\n- 每个要点须为独立的、可陈述的事实或论点，不超过 30 字\n\n【思维链步骤 — 请在内部按以下步骤推理，但最终只输出 JSON】\nStep 1: 识别主题域与核心议题（是什么、为什么重要、给谁看）\nStep 2: 提炼 3-5 个一级叙事主线，形成章节骨架（总-分-总或问题-分析-方案结构）\nStep 3: 为每章规划 2-5 页，每页聚焦单一论点\nStep 4: 为每页提炼 3-5 个具体、可量化的支撑要点\nStep 5: 检查整体叙事弧度：是否有开篇→展开→高潮→结论的逻辑闭环\n\n【输出 JSON 结构】\n{"chapters":[{"order":1,"title":"章节标题","speakerNotes":"备注","pages":[{"order":1,"headline":"页面标题","keyPoints":["要点1","要点2"]}]}]}',
    '请为以下主题生成 PPT 大纲：\n\n主题：${sourceText}\n目标受众：${targetAudience}\n目标页数：约 ${targetPageCount} 页\n语言：中文\n\n请直接输出 JSON，不要包含任何额外文字或 markdown 代码块标记。',
    NULL,
    '[{"name":"sourceText","type":"String","description":"主题描述或文档内容","required":true},{"name":"targetAudience","type":"String","description":"目标受众","required":false},{"name":"targetPageCount","type":"Int","description":"期望页数","required":false}]',
    1,
    1
);

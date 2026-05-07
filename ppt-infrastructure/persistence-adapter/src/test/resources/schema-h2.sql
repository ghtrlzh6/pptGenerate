-- H2-compatible schema for persistence-adapter integration tests
-- Uses H2's MySQL compatibility mode

CREATE TABLE IF NOT EXISTS ppt_project (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    project_id          CHAR(36)        NOT NULL,
    title               VARCHAR(255)    NOT NULL,
    description         TEXT,
    source_type         VARCHAR(20)     NOT NULL,
    source_text         LONGTEXT        NOT NULL,
    status              VARCHAR(30)     NOT NULL DEFAULT 'CREATED',
    target_page_count   INT             DEFAULT 15,
    target_audience     VARCHAR(255)    DEFAULT NULL,
    language            VARCHAR(10)     NOT NULL DEFAULT 'ZH',
    prompt_strategy     VARCHAR(30)     NOT NULL DEFAULT 'COT',
    model_provider      VARCHAR(30)     NOT NULL DEFAULT 'DEEPSEEK',
    model_id            VARCHAR(100)    NOT NULL,
    model_temperature   DECIMAL(3,2)    NOT NULL DEFAULT 0.70,
    model_top_p         DECIMAL(3,2)    NOT NULL DEFAULT 0.90,
    created_by          VARCHAR(100)    DEFAULT NULL,
    created_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    deleted_at          DATETIME(3)     DEFAULT NULL,
    PRIMARY KEY (id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_project_id ON ppt_project(project_id);

CREATE TABLE IF NOT EXISTS ppt_chapter (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    chapter_id      CHAR(36)        NOT NULL,
    project_id      CHAR(36)        NOT NULL,
    chapter_order   INT             NOT NULL DEFAULT 0,
    title           VARCHAR(500)    NOT NULL,
    speaker_notes   TEXT            DEFAULT NULL,
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_chapter_id ON ppt_chapter(chapter_id);

CREATE TABLE IF NOT EXISTS ppt_page (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    page_id         CHAR(36)        NOT NULL,
    chapter_id      CHAR(36)        NOT NULL,
    project_id      CHAR(36)        NOT NULL,
    page_order      INT             NOT NULL DEFAULT 0,
    headline        VARCHAR(500)    NOT NULL,
    key_points      VARCHAR(4000)   NOT NULL DEFAULT '[]',
    speaker_notes   TEXT            DEFAULT NULL,
    content_status  VARCHAR(20)     NOT NULL DEFAULT 'PENDING',
    created_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_page_id ON ppt_page(page_id);

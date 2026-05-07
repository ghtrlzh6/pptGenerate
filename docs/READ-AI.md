# READ-AI.md — AI 开发导航索引

> **给 AI 的说明**：本项目文档已按关注点拆分到 `docs/` 目录。开始任何开发任务前，请先阅读本文件确认需要参考哪些子文档，**不要**同时加载所有文档。

---

## 项目一句话描述

基于 **LangChain4j + Spring Boot 3 + Milvus + Vue 3** 构建的 PPT 智能生成系统：用户输入主题 → LLM 生成结构化大纲（JSON）→ **Apache POI 导出 PPTX 文件** → RAG 检索补全每页内容 → 多维度自动评估。三个研究重点：① Prompt 策略对大纲质量的影响；② 多轮检索策略对内容补全的影响；③ 端到端评估指标体系。

---

## 文档地图

```
docs/
  READ-AI.md              ← 你正在读的文件（导航索引）
  architecture.md         ← 技术栈、六层架构、Maven模块、领域对象、缓存Key、Milvus集合
  dev-phases.md           ← 开发阶段计划 Phase 0-6（10周）
  api/
    common.md             ← 通用响应格式、错误码、SSE事件格式、模型管理、系统接口
    project-outline.md    ← 项目CRUD接口 + 大纲生成接口（含完整Request/Response）
    content-eval.md       ← RAG内容补全接口 + 评估系统接口（含完整Request/Response）
  prompts/
    outline.md            ← 大纲生成的3种Prompt策略（COT/Few-Shot/COT+Few-Shot）+ JSON Schema校验
    rag.md                ← 查询改写/HyDE/内容浓缩/LLM Judge 的具体Prompt模板
  schema/
    core.sql              ← 核心表：ppt_project / ppt_chapter / ppt_page / ppt_page_content
    rag.sql               ← RAG表：knowledge_document / knowledge_chunk / retrieval_log
    llm-history.sql       ← LLM历史表：generation_history / prompt_template
    eval-job.sql          ← 评估表：evaluation_report / evaluation_metric_score / model_comparison / async_job
```

---

## 按任务快速定位

| 开发任务 | 必读文档 |
|---------|----------|
| **所有Session开始前** | `conventions.md`（包结构+框架约定） |
| 搭建项目骨架（Session 0.1） | `config/dependencies.md` → `architecture.md` §3 |
| 配置基础设施（Session 0.2） | `config/application-template.md` → `schema/` 所有SQL |
| 实现 LLM 适配器 | `conventions.md` §3（LangChain4j AiServices）→ `config/dependencies.md` §LangChain4j |
| 实现大纲生成功能 | `prompts/outline.md` → `api/project-outline.md` → `schema/core.sql` |
| **实现 PPTX 文件生成（Session 2.1）** | `schema/core.sql`（章节/页面结构）→ `api/project-outline.md`（下载接口） |
| **开发 Vue 3 前端（Session 2.2-2.3）** | `api/common.md` §SSE格式 → `api/project-outline.md`（所有接口） |
| 实现 RAG 内容补全 | `prompts/rag.md` → `api/content-eval.md` → `schema/rag.sql` |
| 实现评估系统 | `prompts/rag.md` §4-5（Judge Prompt）→ `api/content-eval.md` → `schema/eval-job.sql` |
| 开发 REST Controller | `conventions.md` §2（异常处理）→ `api/common.md` → 对应功能api文件 |
| 实现异步任务/SSE | `conventions.md` §5-6（SSE+虚拟线程）→ `api/common.md` §SSE → `schema/eval-job.sql` |
| 实现 MyBatis-Plus 持久化 | `conventions.md` §4（DO约定+TypeHandler）→ 对应schema SQL |
| 多模型/多策略对比实验 | `prompts/outline.md` §1策略总览 → `schema/eval-job.sql`（model_comparison表）|
| 了解整体开发进度 | `dev-phases.md` |

---

## 关键枚举速查

| 枚举 | 值 |
|------|----|
| `sourceType` | `TOPIC` \| `DOCUMENT` |
| `promptStrategy` | `COT` \| `FEW_SHOT` \| `COT_FEW_SHOT` |
| `modelProvider` | `DEEPSEEK` \| `QWEN` \| `GLM` |
| `projectStatus` | `CREATED` \| `OUTLINE_GENERATING` \| `OUTLINE_DONE` \| `CONTENT_ENRICHING` \| `CONTENT_DONE` \| `EVALUATING` \| `EVALUATED` \| `FAILED` |
| `retrievalStrategy` | `SINGLE_QUERY` \| `MULTI_QUERY` \| `HYDE` |
| `contentStatus` (页面级) | `PENDING` \| `RETRIEVING` \| `ENRICHED` \| `FAILED` |
| `jobStatus` | `QUEUED` \| `RUNNING` \| `COMPLETED` \| `FAILED` \| `CANCELLED` |
| `sseStage` | `QUEUED` \| `GENERATING` \| `VALIDATING` \| `PERSISTING` \| `DONE` \| `ERROR` |

---

## 重要约定

- **Base Path**：所有 REST API 前缀为 `/api/v1`，详见 `api/common.md`
- **数据库**：MySQL 8.0，通过 Flyway 管理迁移，DDL 见 `schema/` 目录
- **向量库**：Milvus 2.4，集合设计见 `architecture.md`
- **Prompt 模板**：存于 DB `prompt_template` 表，通过 FreeMarker 渲染，Redis 缓存 10min
- **LLM 输出**：必须经 JSON Schema 校验（见 `prompts/outline.md`），失败最多重试 2 次
- **异步任务**：大纲生成/内容补全/评估均为异步，返回 `jobId`，通过 SSE 订阅进度

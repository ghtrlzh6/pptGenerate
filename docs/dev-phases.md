# 开发阶段计划

> 导航：[READ-AI.md](../READ-AI.md) | [architecture.md](./architecture.md) | **dev-phases.md**
>
> **Session 说明**：每个 Session 是一次 AI Agent 可独立完成的工作单元，有明确的前置条件、交付文件列表和验证方式。开始每个 Session 前，请先阅读 [READ-AI.md](../READ-AI.md) 确认需要加载哪些文档。

---

## Phase 0 — 基础设施搭建（第 1 周）

### Session 0.1 — Maven 多模块骨架 [x]

**前置条件**：空项目目录  
**参考文档**：`architecture.md` §3（模块划分）  
**交付物**：
- 根 `pom.xml`（多模块父 POM，管理所有依赖版本）
- `ppt-common/pom.xml` + 公共异常类 `BusinessException`、枚举 `SourceType` / `PromptStrategy` / `ModelProvider`
- `ppt-domain/pom.xml`（空模块，仅 pom）
- `ppt-application/pom.xml`（空模块）
- `ppt-api/pom.xml`（空模块）
- `ppt-infrastructure/pom.xml` + 子模块 pom（llm/rag/search/persistence/cache）
- `ppt-evaluation/pom.xml`（空模块）
- `ppt-bootstrap/pom.xml` + 启动类 `PptApplication.java`

**验证**：`mvn compile` 无报错

---

### Session 0.2 — 基础设施配置 [x]

**前置条件**：Session 0.1 完成  
**参考文档**：`architecture.md` §2（技术栈）、`schema/` 目录所有 SQL  
**交付物**：
- `ppt-bootstrap/src/main/resources/application.yml`（MySQL / Redis / Milvus / LangChain4j 配置）
- `ppt-bootstrap/src/main/resources/application-local.yml`（本地开发覆盖配置）
- `docker-compose.yml`（MySQL 8.0、Redis 7、Milvus 2.4 + Etcd + MinIO）
- Flyway 迁移脚本：`V1__core.sql` / `V2__rag.sql` / `V3__llm_history.sql` / `V4__eval_job.sql`（直接复制 `schema/` 目录内容）
- `SpringDoc` OpenAPI 基础配置 Bean

**验证**：`docker-compose up -d` 后应用启动，`GET /actuator/health` 返回 UP，Flyway 执行 4 条迁移成功

---

### Session 0.3 — LangChain4j 接入与 smoke test [x]

**前置条件**：Session 0.2 完成  
**参考文档**：`architecture.md` §2、`api/common.md` §模型管理  
**交付物**：
- `LangChain4jConfig.java`：注册 DeepSeek / Qwen / GLM 三个 `ChatLanguageModel` Bean（通过 provider 枚举切换）
- `ModelController.java`：实现 `GET /api/v1/models`、`POST /api/v1/models/test`、`PUT /api/v1/models/{modelId}/default`
- `ModelTestRequest.java` / `ModelTestResponse.java` DTO

**验证**：`POST /api/v1/models/test` Body `{"provider":"DEEPSEEK","modelId":"deepseek-chat"}` 返回成功响应，latencyMs 有值

---

## Phase 1 — 大纲生成 MVP（第 2-3 周）

### Session 1.1 — 领域层实体与端口定义 [x]

**前置条件**：Session 0.2 完成（表已存在）  
**参考文档**：`architecture.md` §5（领域对象）、`schema/core.sql`  
**交付物**（均在 `ppt-domain` 模块）：
- `OutlineProject.java`（聚合根）、`OutlineChapter.java`、`OutlinePage.java`、`PageContent.java`
- 端口接口：`OutlineProjectRepository.java`、`LlmPort.java`、`AsyncJobPort.java`
- `GeneratedOutline.java`（LLM 输出反序列化目标，含 chapters/pages/keyPoints）

**验证**：模块编译通过，无循环依赖

---

### Session 1.2 — Prompt 模板加载与 FreeMarker 渲染 [x]

**前置条件**：Session 1.1 完成  
**参考文档**：`prompts/outline.md` §2（COT Prompt 原文）  
**交付物**：
- `PromptTemplateRepository.java`（MyBatis-Plus，查 `prompt_template` 表）
- `PromptTemplateCache.java`（Redis 缓存，Key：`prompt:template:{genType}:{strategy}:{lang}`，TTL 10min）
- `PromptRenderService.java`（FreeMarker 渲染，输入模板字符串+变量Map，输出渲染后字符串）
- `V3__llm_history.sql` 中的 `INSERT` 初始化数据确认已执行

**验证**：单元测试验证 COT 策略中文模板能正确渲染 `${sourceText}` 等变量

---

### Session 1.3 — LLM 适配器与 JSON Schema 校验 [x]

**前置条件**：Session 0.3、1.2 完成  
**参考文档**：`prompts/outline.md` §5（JSON Schema 校验规则）  
**交付物**：
- `LangChain4jLlmAdapter.java`（实现 `LlmPort`，支持三模型切换，调用 AiServices）
- `OutlineJsonSchemaValidator.java`（使用 `json-schema-validator` 库校验 LLM 输出）
- `LlmRetryService.java`（失败重试逻辑：最多2次，第1次追加纠错提示，第2次做字符串清洗后重试）
- `GenerationHistoryRepository.java`（持久化 `generation_history`）

**验证**：单元测试：mock LLM 返回非法JSON → 验证重试逻辑触发，第3次后抛出 `LlmOutputException`

---

### Session 1.4 — 大纲生成领域服务 [x]

**前置条件**：Session 1.2、1.3 完成  
**参考文档**：`prompts/outline.md` §2、`architecture.md` §6 流程A  
**交付物**：
- `OutlineGenerationDomainService.java`：
  - `generateOutline(projectId, strategy, modelConfig)` 方法
  - 调用 `PromptRenderService` 组装 System/User Prompt
  - 调用 `LangChain4jLlmAdapter` 获取 LLM 输出
  - 调用 `OutlineJsonSchemaValidator` 校验
  - 失败时委托 `LlmRetryService`
  - 成功后返回 `GeneratedOutline`

**验证**：集成测试（真实调用 DeepSeek），输入"碳中和"，返回合法 `GeneratedOutline`，章节数在 [3,10] 范围内

---

### Session 1.5 — 持久化适配器（章节/页面）[x]

**前置条件**：Session 1.1 完成  
**参考文档**：`schema/core.sql`  
**交付物**：
- `PptProjectMapper.java` + `PptProjectDO.java`（MyBatis-Plus，对应 `ppt_project`）
- `PptChapterMapper.java` + `PptChapterDO.java`（对应 `ppt_chapter`）
- `PptPageMapper.java` + `PptPageDO.java`（对应 `ppt_page`，`key_points` JSON 字段用 `JacksonTypeHandler`）
- `OutlineProjectRepositoryImpl.java`（实现领域端口，含 DO ↔ 领域对象转换）

**验证**：Testcontainers 集成测试：保存一个含3章9页的 `OutlineProject`，再查询验证数据完整

---

### Session 1.6 — 应用服务、异步任务与 SSE ✅

**前置条件**：Session 1.4、1.5 完成  
**参考文档**：`api/project-outline.md`、`api/common.md` §SSE格式  
**交付物**：
- `AsyncJobRepositoryImpl.java`（持久化 `async_job` 表）
- `SseEmitterRegistry.java`（管理 projectId → SseEmitter 的映射，支持超时清理）
- `OutlineApplicationService.java`：
  - `createProject(request)` → 持久化 `ppt_project`
  - `triggerGenerate(projectId, request)` → 创建 `async_job`，提交虚拟线程执行
  - 执行过程中通过 `SseEmitterRegistry` 推送进度事件

**验证**：调用 `triggerGenerate` 后，SSE 客户端能收到 `GENERATING` → `PERSISTING` → `DONE` 事件序列

---

### Session 1.7 — API Controller 层 ✅

**前置条件**：Session 1.6 完成  
**参考文档**：`api/project-outline.md`、`api/common.md` §通用响应信封  
**交付物**：
- `ApiResponse.java`（通用响应包装，含 code/message/data/traceId）
- `GlobalExceptionHandler.java`（`@RestControllerAdvice`，统一异常 → 错误码映射）
- `ProjectController.java`：`POST /projects`、`GET /projects`、`GET /projects/{id}`、`DELETE`、`GET export`
- `OutlineController.java`：`POST generate`、`GET stream`（SSE）、`GET outlines`、`PUT outlines`
- 所有 Request/Response DTO（参照 `api/project-outline.md` 中的 JSON 示例）

**验证**：Swagger UI 可访问，用 curl 完成端到端：创建项目 → 触发生成 → 订阅SSE → 获取大纲

---

## Phase 2 — PPT 文件生成与前端 MVP（第 4-5 周）[x]

> **目标（行走骨架）**：在已有大纲生成后端的基础上，最快速度交付端到端可演示的完整产品。  
> 固定使用单一模型（DeepSeek + COT 策略），不引入 RAG 复杂度。  
> 完成本 Phase 后，用户可在浏览器中完成：输入主题 → 观看生成进度 → 预览大纲 → 下载 PPTX 文件。

---

### Session 2.1 — PPTX 文件生成后端 [x]

**前置条件**：Session 1.5 完成（大纲数据已持久化）  
**参考文档**：`schema/core.sql`（`ppt_chapter` / `ppt_page` 结构）  
**技术选型**：Apache POI `poi-ooxml` 5.x  
**交付物**：
- `ppt-infrastructure/ppt-generator-adapter/pom.xml`（新增子模块，引入 `poi-ooxml` 依赖）
- `ppt-domain` 中新增领域端口 `PptGeneratorPort.java`（`byte[] generate(String projectId, PptTheme theme)`）
- `PptTheme.java` 枚举（`BLUE_BUSINESS` / `WHITE_MINIMAL` / `DARK_TECH`，三套内置配色）
- `PptxGeneratorAdapter.java`（实现 `PptGeneratorPort`）：
  - 从 `OutlineProjectRepository` 加载章节 + 页面 + 要点
  - 生成 PPTX 结构：封面页（项目标题 + 副标题）→ 每章节标题分隔页 → 每页内容页（headline 作标题 + keyPoints 作项目符号列表）
  - 通过 `PptTheme` 枚举切换 POI 主题色与背景色
- `PptGenerationApplicationService.java`（`ppt-application`）：调用端口，返回字节流
- `ProjectController.java` 补充 `GET /projects/{projectId}/download/ppt?theme=BLUE_BUSINESS`（响应头 `Content-Disposition: attachment; filename=...`）

**验证**：curl 下载 PPTX，用 Office/WPS 打开，幻灯片数量 = 1（封面）+ 章节数 + 内容页总数，要点以 BulletList 形式呈现

---

### Session 2.2 — Vue 3 前端 MVP [x]

**前置条件**：Session 1.7（所有大纲生成后端接口完成）、Session 2.1 完成  
**技术栈**：Vue 3 + Vite + Element Plus + Pinia + Vue Router 4  
**交付物**（目录 `ppt-frontend/`，独立 Vite 项目）：
- 路由与布局框架：
  - `/` → `ProjectListView.vue`（项目卡片分页列表，支持删除）
  - `/projects/new` → `ProjectCreateView.vue`（创建表单）
  - `/projects/:id` → `ProjectDetailView.vue`（生成 + 预览 + 下载）
- `ProjectCreateView.vue`：表单字段（标题、主题文本/文档、目标受众、目标页数），提交后跳转详情页
- `ProjectDetailView.vue`：
  - "开始生成大纲"按钮 → `EventSource` 订阅 SSE → 步骤进度条（`GENERATING` / `PERSISTING` / `DONE`）
  - 大纲树形展示（`el-tree`：章节折叠/展开，页面列表，要点 `el-tag`）
  - "下载 PPTX"按钮（主题下拉选择 + 调用 download 接口，`Blob` 触发浏览器下载）
- `vite.config.js` 开发代理：`/api` → `http://localhost:8080`

**验证**：浏览器访问 `http://localhost:5173`，完整走通：填写表单 → 观察 SSE 进度条变化 → 大纲树渲染 → 下载并打开 PPTX

---

### Session 2.3 — 前后端联调与容器化部署 [x]

**前置条件**：Session 2.2 完成  
**交付物**：
- `ppt-bootstrap/.../config/CorsConfig.java`：开发环境允许 `http://localhost:5173`，生产环境通过配置项控制
- `ppt-frontend/Dockerfile`：两阶段构建（`node:20-alpine` 编译 → `nginx:alpine` 托管静态文件）
- `ppt-frontend/nginx.conf`：SPA 路由支持（`try_files $uri /index.html`），`/api/` 反向代理到后端
- `docker-compose.yml` 补充 `frontend` 服务（`depends_on: backend`，映射 80 端口）

**验证**：`docker-compose up -d` 后访问 `http://localhost`，全部功能可用；`/actuator/health` 返回 UP

---

## Phase 3 — 多模型多策略对比（第 6 周）

> **目标**：在可用网站基础上，增加模型选择和 Prompt 策略切换能力，支持多变体大纲并行生成与对比展示。

### Session 3.1 — GLM / Qwen 适配器 [x]

**前置条件**：Session 0.3 完成  
**参考文档**：`architecture.md` §2  
**交付物**：
- `LangChain4jConfig.java` 中补充 GLM-4 和 Qwen-Plus 的 `ChatLanguageModel` Bean
- 更新 `LangChain4jLlmAdapter.java`，根据 `ModelProvider` 枚举路由到对应 Bean
- `application.yml` 中补充 GLM / Qwen API Key 配置项

**验证**：`POST /api/v1/models/test` 对 QWEN 和 GLM 均返回成功

---

### Session 3.2 — Few-Shot / COT+Few-Shot Prompt 策略 [x]

**前置条件**：Session 1.2 完成  
**参考文档**：`prompts/outline.md` §3、§4  
**交付物**：
- 向 `prompt_template` 表插入 `FEW_SHOT` 和 `COT_FEW_SHOT` 两条模板数据（SQL 脚本）
- `PromptRenderService.java` 支持 `few_shot_examples` JSON 字段的拼接逻辑
- 更新 `OutlineGenerationDomainService.java`，根据 strategy 选择对应模板

**验证**：单元测试验证 FEW_SHOT 策略渲染结果中包含示例输入输出文本

---

### Session 3.3 — 多变体并行对比接口与前端对比视图 [x]

**前置条件**：Session 3.1、3.2、1.6 完成  
**参考文档**：`api/project-outline.md` §POST /outlines/compare  
**交付物（后端）**：
- `ModelComparisonMapper.java` + `ModelComparisonDO.java`（持久化 `model_comparison`）
- `OutlineCompareService.java`：接收 variants 列表，使用 `CompletableFuture` 并行触发 N 个生成任务，聚合结果后存入 `model_comparison`
- `OutlineController.java` 补充 `POST /outlines/compare` 端点

**交付物（前端）**：
- `ProjectDetailView.vue` 增加模型/策略选择下拉框（`el-select`）
- 新增 `CompareView.vue`：左右分栏展示多版本大纲，高亮差异章节，支持选择一个版本"设为主版本"

**验证**：提交3个变体对比请求，`model_comparison` 表写入1行，`variants` JSON 含3个元素；前端并排展示3列大纲

---

## Phase 4 — 文档索引与 RAG 内容补全（第 7-8 周）

### Session 4.1 — 文档上传与文本提取 [x]

**前置条件**：Session 1.5 完成（`knowledge_document` 表已存在）  
**参考文档**：`api/content-eval.md` §POST /knowledge/documents、`schema/rag.sql`  
**交付物**：
- `KnowledgeDocumentMapper.java` + `KnowledgeDocumentDO.java`
- `DocumentTextExtractor.java`：支持 PDF（Apache PDFBox）/ TXT / Markdown 提取纯文本
- `KnowledgeController.java`：`POST /knowledge/documents`（multipart）、`GET /knowledge/documents`、`DELETE /knowledge/documents/{docId}`
- 上传后异步触发索引任务（创建 `async_job`，type=`DOC_INDEX`）
- 前端 `ProjectDetailView.vue` 增加"上传参考文档"区域（`el-upload`）

**验证**：上传一个 PDF 文件，`knowledge_document` 表写入1行，`embedding_status=PROCESSING`

---

### Session 4.2 — 文档分块与 Embedding [x]

**前置条件**：Session 4.1 完成  
**参考文档**：`architecture.md` §6 流程C、`schema/rag.sql`  
**交付物**：
- `RecursiveCharacterTextSplitter.java`（512 tokens / 64 overlap，使用 LangChain4j `DocumentSplitter`）
- `EmbeddingAdapter.java`（封装 LangChain4j `EmbeddingModel`，使用 Qwen text-embedding-v3）
- `KnowledgeChunkMapper.java` + `KnowledgeChunkDO.java`
- `DocumentIndexingService.java`：分块 → 生成 embedding → 写 Milvus → 写 `knowledge_chunk` → 更新 `knowledge_document.embedding_status=DONE`

**验证**：索引一篇5000字文章，`knowledge_chunk` 写入约10条，Milvus 集合向量数匹配

---

### Session 4.3 — Milvus 检索适配器（SINGLE_QUERY）[x]

**前置条件**：Session 4.2 完成  
**参考文档**：`architecture.md` §11（Milvus集合设计）  
**交付物**：
- `MilvusConfig.java`（`MilvusServiceClient` Bean，自动创建 `ppt_global_knowledge` 集合和 HNSW 索引）
- `MilvusRetrievalAdapter.java`：实现 `SINGLE_QUERY` 策略——embed(headline) → top-K 检索 → 返回 `List<RetrievedChunk>`
- `RetrievedChunk.java`（chunkId, chunkText, score, docId, fileName）
- `KnowledgeSearchController.java`：`POST /knowledge/search`（调试端点）

**验证**：调用搜索接口，能从 Milvus 返回相关 chunk，score 在 [0,1] 范围

---

### Session 4.4 — 内容浓缩服务 [x]

**前置条件**：Session 4.3、1.3 完成  
**参考文档**：`prompts/rag.md` §3（内容浓缩Prompt）  
**交付物**：
- 向 `prompt_template` 插入 `CONDENSATION` 类型模板（SQL 脚本，Prompt 内容取自 `prompts/rag.md`）
- `ContentCondensationService.java`：接收 page 信息 + chunks → 渲染 Prompt → 调用 LLM → 解析输出 JSON → 返回 `EnrichedContent`
- `EnrichedContent.java`（enrichedText, keyPointsEnriched, citations）
- `PptPageContentMapper.java` + `PptPageContentDO.java`（持久化 `ppt_page_content`）

**验证**：单元测试（mock LLM）验证输出 JSON 能正确解析为 `EnrichedContent`

---

### Session 4.5 — 内容补全应用服务与 API [x]

**前置条件**：Session 4.3、4.4、1.6 完成  
**参考文档**：`api/content-eval.md` §1、`architecture.md` §6 流程B  
**交付物（后端）**：
- `RetrievalLogMapper.java` + `RetrievalLogDO.java`（持久化 `retrieval_log`）
- `ContentEnrichApplicationService.java`：
  - 遍历项目所有 PENDING 页面
  - 每页用 `CompletableFuture` 并行执行：SINGLE_QUERY检索 → 浓缩 → 持久化
  - 更新 `async_job` 进度，SSE 推送 `CONTENT_PROGRESS` 事件
- `ContentController.java`：`POST /content/enrich`、`GET /content/enrich/status`、`GET /content/enrich/stream`、`PUT /pages/{pageId}/content`

**交付物（前端）**：
- `ProjectDetailView.vue` 增加"补全内容"按钮，触发后显示每页进度；内容补全完成后，页面卡片展示 `enrichedText` 和引用来源
- 重新生成 PPTX 时自动使用 `enrichedText`（若已补全）替代原始 keyPoints

**验证**：触发补全后，15页大纲全部变为 `ENRICHED`，`ppt_page_content` 写入15条，下载 PPTX 内容更丰富

---

## Phase 5 — 高级检索策略（第 9 周）

### Session 5.1 — 查询改写与 MULTI_QUERY 策略

**前置条件**：Session 4.3 完成  
**参考文档**：`prompts/rag.md` §1（查询改写Prompt）、`architecture.md` §7  
**交付物**：
- 向 `prompt_template` 插入 `QUERY_REWRITE` 模板（SQL）
- `QueryRewritingService.java`：LLM 改写页面标题 → 生成3-5个查询 → 返回 `List<String>`
- 更新 `MilvusRetrievalAdapter.java`，增加 `MULTI_QUERY` 分支：多查询 → 各自检索 → RRF 重排合并 → top-K

**验证**：对同一页面，MULTI_QUERY 返回的 chunk 数量 ≥ SINGLE_QUERY（召回率更高）

---

### Session 5.2 — HyDE 策略

**前置条件**：Session 4.3 完成  
**参考文档**：`prompts/rag.md` §2（HyDE Prompt）  
**交付物**：
- 向 `prompt_template` 插入 `HYDE` 模板（SQL）
- 更新 `MilvusRetrievalAdapter.java`，增加 `HYDE` 分支：生成假设文档 → embed → 检索
- 更新 `retrieval_log` 写入逻辑，记录 `rewritten_queries`（HYDE 时记录假设文档片段）

**验证**：HYDE 策略的 top-1 chunk 相关性（人工判断）优于 SINGLE_QUERY

---

### Session 5.3 — 网络搜索增强

**前置条件**：Session 4.5 完成  
**参考文档**：`architecture.md` §2（SerpAPI/Bing）  
**交付物**：
- `SerpApiAdapter.java`：调用 SerpAPI，返回 `List<WebSearchResult>`（title, snippet, url）
- `BingSearchAdapter.java`（可选）
- 更新 `ContentEnrichApplicationService.java`：当 `webSearchEnabled=true` 时，将 web 结果转为临时 chunk，与向量检索结果合并后送入浓缩

**验证**：`webSearchEnabled=true` 时，`retrieval_log.web_search_used=1`，引用来源中出现网络来源

---

## Phase 6 — 评估系统（第 10 周）

### Session 6.1 — 规则与统计类评分器

**前置条件**：Session 1.5 完成  
**参考文档**：`architecture.md` §8（评估指标体系）  
**交付物**：
- `Scorer.java` 接口（`ScoreResult score(ScorerInput input)`）
- `StructuralRationalityScorer.java`：章节数[3-10]、每章页数[1-8]、要点数≤6，违规扣分
- `InfoDensityScorer.java`：统计每页 token 数 / 目标 token 数（250），计算比值得分
- `KeywordCoverageScorer.java`：对 sourceText 做 TF-IDF，取 Top-20 关键词，统计大纲覆盖比例
- `ScoreResult.java`（score, explanation, rawData）

**验证**：单元测试验证三个评分器对边界输入的得分正确

---

### Session 6.2 — Embedding 类评分器

**前置条件**：Session 4.2 完成（EmbeddingAdapter 可用）  
**参考文档**：`architecture.md` §8  
**交付物**：
- `CoherenceScorer.java`：对相邻页 headline 各自 embed，计算余弦相似度，取均值和方差作为得分依据

**验证**：对有主题突变的大纲评分明显低于主题连贯的大纲

---

### Session 6.3 — LLM Judge 评分器

**前置条件**：Session 1.3 完成（LLM调用可用）  
**参考文档**：`prompts/rag.md` §4、§5（Judge Prompt 原文）  
**交付物**：
- 向 `prompt_template` 插入 `EVAL_JUDGE` 类型的两条模板（`FACTUAL_ACCURACY` / `NARRATIVE_FLOW`，SQL）
- `FactualAccuracyScorer.java`：调用 LLM Judge，解析输出 JSON 的 score/issues/explanation
- `NarrativeFlowScorer.java`：同上，解析 score/dimensionScores/strengths/weaknesses

**验证**：对含明显事实错误的页面，`FactualAccuracyScorer` 得分 < 60

---

### Session 6.4 — 评估编排、持久化与 API

**前置条件**：Session 6.1、6.2、6.3 完成  
**参考文档**：`api/content-eval.md` §3、`schema/eval-job.sql`  
**交付物**：
- `EvaluationReportMapper.java` + `EvaluationMetricScoreMapper.java`（对应两张表）
- `EvaluationOrchestrator.java`：并行执行6个评分器，加权汇总 `overall_score`，持久化报告
- `EvaluationApplicationService.java`：创建 `async_job`，异步触发 `EvaluationOrchestrator`
- `EvaluationController.java`：`POST /evaluate`、`GET /evaluate/reports`、`GET /evaluate/reports/{id}`、`POST /evaluate/benchmark`、`GET /evaluate/metrics`

**验证**：触发评估后，`evaluation_report` 含 `overall_score`，`evaluation_metric_score` 含6行

---

### Session 6.5 — 前端评估可视化（雷达图 + 热力图）

**前置条件**：Session 6.4 完成  
**参考文档**：`api/content-eval.md` §3（报告Response结构）  
**交付物**：
- Vue 3 评估报告页面（`EvaluationReportView.vue`）：ECharts 雷达图（6维度分数）、页面级热力图（infoDensity × factualAccuracy）
- 路由 `/projects/:id/report`
- `ProjectDetailView.vue` 增加"查看评估报告"入口按钮

**验证**：页面正确渲染雷达图，热力图颜色深浅与分数对应

---

## Phase 7 — 优化、测试与打磨（第 11-12 周）

### Session 7.1 — Redis 缓存与限流

**前置条件**：Phase 1-6 核心功能完成  
**参考文档**：`architecture.md` §9（Redis Key 设计）  
**交付物**：
- `OutlineCacheService.java`：大纲缓存（`project:{projectId}:outline`，30min TTL）
- `EvalReportCacheService.java`：评估报告缓存（`eval:report:{projectId}:latest`，15min TTL）
- `LlmRateLimiter.java`：基于 Redis Counter 实现 per-provider 限流（`ratelimit:{provider}`，1min 窗口）

**验证**：重复调用 `GET /outlines` 第2次响应 < 5ms（命中缓存）

---

### Session 7.2 — Micrometer 监控指标

**前置条件**：Session 0.2 完成  
**参考文档**：`architecture.md` §2  
**交付物**：
- `LlmMetrics.java`：注册 `llm.call.duration`（直方图）、`llm.token.count`（计数器，按 provider/model 分组）
- `RagMetrics.java`：注册 `rag.retrieval.duration`、`rag.chunk.count`
- Prometheus endpoint 配置（`/actuator/prometheus`）

**验证**：`GET /actuator/prometheus` 中出现 `llm_call_duration` 指标

---

### Session 7.3 — 导出增强与集成测试套件

**前置条件**：Phase 1-2 完成  
**交付物**：
- `OutlineExportService.java`：在现有 PPTX 导出基础上补充 Markdown 导出（章节/页面层级格式）
- `ProjectController.java` 补充 `GET /projects/{id}/export?format=MARKDOWN`
- Testcontainers 集成测试套件（`PptIntegrationTest.java`）：覆盖3个端到端场景（医疗AI / 碳中和 / 供应链数字化），验证从创建项目到大纲生成 + PPTX 下载全流程

**验证**：3个领域测试全部通过，导出的 Markdown 和 PPTX 格式均正确

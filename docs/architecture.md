# 架构总览

> 导航：[READ-AI.md](../READ-AI.md) | **architecture.md** | [dev-phases.md](./dev-phases.md)

---

## 1. 项目背景与目标

本系统基于 LLM + RAG 技术，将用户输入的简短主题或长文档转译为结构化 PPT 叙事骨架，并通过 RAG 与 DeepResearch 技术自动检索、筛选、浓缩外部知识，为每页 PPT 补充高质量的文字、数据与论据。

**三个核心研究点：**
1. **大纲结构化生成**：研究不同 Prompt 策略（CoT、Few-Shot）及 JSON Schema 约束对大纲质量的影响，对比 Qwen / GLM / DeepSeek 生成稳定性。
2. **知识检索与内容补全**：探索查询改写与多轮检索策略，研究如何将检索长文本浓缩为单页 PPT 精炼内容。
3. **端到端评估体系**：构建 PPT 大纲与内容质量的评估指标，结合人工评测与自动化指标进行系统评估。

---

## 2. 技术栈

| 分类 | 技术选型 | 说明 |
|------|----------|------|
| 后端框架 | Java 17 + Spring Boot 3.x | 主体框架，虚拟线程支持异步 LLM 调用 |
| AI 集成 | LangChain4j 0.35.x | LLM/Embedding 多模型统一抽象，支持 AiServices 结构化输出 |
| 大语言模型 | DeepSeek / Qwen / GLM | 三模型对比，通过 LangChain4j Adapter 切换 |
| 向量数据库 | Milvus 2.4 | 存储文档 Chunk 向量，支持 HNSW 索引，COSINE 相似度 |
| 关系数据库 | MySQL 8.0 | 存储项目、大纲、评估等结构化数据 |
| 缓存 | Redis 7 | 任务进度、提示词模板、大纲缓存、LLM 限流 |
| 数据库迁移 | Flyway 10.x | 版本化 DDL 管理 |
| ORM | MyBatis-Plus 3.5.x | 简化 CRUD，支持 JSON 字段映射 |
| Web 搜索 | SerpAPI / Bing Search API | RAG 外部知识检索增强 |
| 模板引擎 | FreeMarker | Prompt 模板变量渲染 |
| 前端 | Vue 3 + Element Plus | SPA 前端，EventSource SSE 流式渲染 |
| API 文档 | SpringDoc OpenAPI 3.1 | 自动生成 Swagger UI |
| 监控 | Micrometer + Prometheus | LLM 调用延迟、Token 用量等指标 |
| 容器化 | Docker + Docker Compose | 本地开发环境一键启动 |
| 测试 | JUnit 5 + Testcontainers | 集成测试使用真实 MySQL/Redis/Milvus 容器 |
| 构建 | Maven 多模块 | 模块化管理依赖 |

---

## 3. Maven 多模块结构

```
pptOutlineGenerate/
├── ppt-bootstrap/          # Spring Boot 启动类、全局配置、Docker 资源
├── ppt-api/                # REST Controller、DTO、OpenAPI 定义
├── ppt-application/        # 应用服务层：用例编排、事务边界
├── ppt-domain/             # 领域核心：业务逻辑、聚合根、端口接口
├── ppt-infrastructure/     # 基础设施适配层
│   ├── llm-adapter/        # LangChain4j：Qwen/GLM/DeepSeek 适配
│   ├── rag-adapter/        # Milvus 向量检索适配
│   ├── search-adapter/     # SerpAPI / Bing 网络搜索适配
│   ├── persistence-adapter/# MyBatis-Plus：MySQL 持久化
│   └── cache-adapter/      # Redis 缓存适配
├── ppt-evaluation/         # 评估模块：各维度评分器、评估编排
└── ppt-common/             # 公共 DTO、异常、常量、工具类
```

**模块依赖关系：**
```
ppt-bootstrap
  ├── ppt-api → ppt-application → ppt-domain → ppt-common
  ├── ppt-infrastructure → ppt-domain
  └── ppt-evaluation → ppt-domain
```

---

## 4. 六层架构

```
┌─────────────────────────────────────────────────────────┐
│  Presentation Layer（展现层）                            │
│  Vue 3 前端 / Swagger UI                                │
├─────────────────────────────────────────────────────────┤
│  API Layer（接口层）— ppt-api                           │
│  REST Controller、DTO 校验、SSE 流式推送                │
├─────────────────────────────────────────────────────────┤
│  Application Layer（应用层）— ppt-application           │
│  用例编排、事务边界、异步任务调度、事件发布              │
├─────────────────────────────────────────────────────────┤
│  Domain Layer（领域层）— ppt-domain                     │
│  业务逻辑、聚合根、领域服务、端口接口定义（六边形）     │
├─────────────────────────────────────────────────────────┤
│  Infrastructure Layer（基础设施层）— ppt-infrastructure  │
│  LLM、向量库、搜索、MySQL、Redis 适配实现               │
├─────────────────────────────────────────────────────────┤
│  Evaluation Layer（评估层）— ppt-evaluation             │
│  多维度评分器、LLM Judge、评估结果聚合                  │
└─────────────────────────────────────────────────────────┘
```

---

## 5. 关键领域对象

| 聚合根 | 核心字段 |
|--------|----------|
| `OutlineProject` | projectId, title, sourceType, sourceText, status, modelConfig, promptStrategy |
| `OutlineChapter` | chapterId, projectId, order, title, speakerNotes |
| `OutlinePage` | pageId, chapterId, order, headline, keyPoints[], contentStatus |
| `PageContent` | pageId, enrichedText, sourceCitations[], retrievalQueries[], tokenCount |
| `KnowledgeDocument` | docId, projectId, sourceType, originalText, embeddingStatus |
| `EvaluationReport` | reportId, projectId, outlineScore, contentScore, overallScore |

---

## 6. 核心处理流程

### 流程 A — 大纲生成
```
用户输入 topic/文档
  → OutlineController (SSE 通道建立)
  → OutlineApplicationService (加载 PromptTemplate)
  → OutlineGenerationDomainService (组装 CoT/FewShot Prompt)
  → LangChain4jLlmAdapter (调用 DeepSeek/Qwen/GLM)
  → JsonSchemaValidator (校验 JSON，失败最多重试2次)
  → 持久化 ppt_chapter + ppt_page + generation_history
  → SSE 推送完成事件 → 前端渲染大纲树
```

### 流程 B — 内容补全（RAG 流水线）
```
触发补全请求
  → 创建 async_job (QUEUED)
  → 每页并行处理（CompletableFuture）：
      1. QueryRewritingService：LLM 改写为 3-5 个检索查询
      2. MilvusRetrievalAdapter：embedding + 向量检索，合并去重
      3. SerpApiAdapter（可选）：网络搜索补充 chunks
      4. ChunkRanker：RRF 重排，取 top-K
      5. ContentCondensationService：LLM 浓缩为单页精炼文本
  → 持久化 ppt_page_content + retrieval_log
  → 更新 async_job 进度 → SSE 推送
```

### 流程 C — 文档索引（RAG 入库）
```
上传文档
  → 文本提取（PDF/TXT/Markdown）
  → RecursiveCharacterTextSplitter（512 tokens / 64 overlap）
  → EmbeddingModel（text-embedding-v3）生成向量
  → MilvusEmbeddingStore 写入向量
  → 持久化 knowledge_document + knowledge_chunk
```

### 流程 D — 评估流程
```
触发评估
  → 并行运行 6 个评分器：
      StructuralRationalityScorer  （规则：层级合理性）
      InfoDensityScorer            （统计：信息密度）
      KeywordCoverageScorer        （TF-IDF：关键词覆盖率）
      CoherenceScorer              （余弦相似度：相邻页连贯性）
      FactualAccuracyScorer        （LLM Judge：事实准确性）
      NarrativeFlowScorer          （LLM Judge：叙事流畅度）
  → 加权汇总 overall_score
  → 持久化 evaluation_report + evaluation_metric_score
```

---

## 7. RAG 检索策略对比

| 策略 | 实现逻辑 | 适用场景 |
|------|----------|----------|
| `SINGLE_QUERY` | embed(headline) → top-K | 基线策略，快速 |
| `MULTI_QUERY` | LLM 改写 3-5 个查询 → 各自检索 → RRF 重排合并 | 提升召回率 |
| `HYDE` | LLM 生成"假设理想段落" → embed 该段落 → 检索 | 提升语义匹配精度 |

---

## 8. 评估指标体系

| 指标 | 粒度 | 计算方式 | 权重 |
|------|------|----------|------|
| 结构合理性 | 大纲级 | 规则：章节数[3-10]，每章页数[1-8]，要点数≤6 | 20% |
| 信息密度 | 页面级 | Token 数/目标 Token 数比值 | 15% |
| 关键词覆盖率 | 大纲级 | TF-IDF Top-20 词在大纲中的覆盖比例 | 20% |
| 连贯性 | 大纲级 | 相邻页标题 Embedding 余弦相似度分布 | 15% |
| 事实准确性 | 页面级 | LLM Judge：内容与引用来源的事实一致性 | 20% |
| 叙事流畅度 | 大纲级 | LLM Judge：整体叙事逻辑性 | 10% |

---

## 9. Redis 缓存设计

| Key 模式 | 类型 | TTL | 用途 |
|---------|------|-----|------|
| `job:{jobId}:progress` | Hash | 1h | 异步任务进度快速查询 |
| `project:{projectId}:outline` | String (JSON) | 30min | 大纲缓存 |
| `prompt:template:{genType}:{strategy}:{lang}` | String | 10min | Prompt 模板缓存 |
| `model:config:active` | Hash | 无 | 当前活跃模型配置 |
| `eval:report:{projectId}:latest` | String | 15min | 最新评估报告缓存 |
| `ratelimit:{provider}` | Counter | 1min | LLM API 限流 |

---

## 10. Milvus 向量集合设计

**`ppt_global_knowledge`**（共享文档库）：
```
Fields: id(VARCHAR), doc_id(VARCHAR), chunk_text(VARCHAR 4096),
        embedding(FLOAT_VECTOR 1536), source_type(VARCHAR), created_at(INT64)
Index: HNSW (M=16, efConstruction=200)
Metric: COSINE
```

**`ppt_project_{projectId}`**（项目私有知识库，按需创建）：
```
同上，额外增加 project_id(VARCHAR) 字段
```

---

## 11. 关键文件路径（待创建）

```
ppt-bootstrap/src/main/resources/
  application.yml
  db/migration/V1__core.sql
  db/migration/V2__rag.sql
  db/migration/V3__llm_history.sql
  db/migration/V4__eval_job.sql
  docker-compose.yml

ppt-domain/src/main/java/com/ppt/domain/
  outline/OutlineGenerationDomainService.java   # Prompt 组装 + JSON 校验 + 重试
  content/QueryRewritingService.java            # 查询改写
  content/ContentCondensationService.java       # 检索结果浓缩
  evaluation/port/EvaluationPort.java           # 评估端口接口

ppt-infrastructure/
  llm-adapter/.../LangChain4jLlmAdapter.java    # 多模型适配
  rag-adapter/.../MilvusRetrievalAdapter.java   # 向量检索（三种策略）
  search-adapter/.../SerpApiAdapter.java        # 网络搜索

ppt-evaluation/.../EvaluationOrchestrator.java  # 并行评分器调度
```

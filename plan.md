# PPT大纲智能生成与内容补全系统 — 开发计划

## 1. 项目背景与目标

本系统基于 LLM + RAG 技术，将用户输入的简短主题或长文档转译为结构化 PPT 叙事骨架，并通过 RAG 与 DeepResearch 技术自动检索、筛选、浓缩外部知识，为每页 PPT 补充高质量的文字、数据与论据。

**三个核心研究点：**
1. **大纲结构化生成**：研究不同 Prompt 策略（思维链 CoT、少样本 Few-Shot）及 JSON Schema 约束对大纲质量的影响，对比 Qwen / GLM / DeepSeek 生成稳定性。
2. **知识检索与内容补全**：探索查询改写与多轮检索策略，研究如何将检索长文本浓缩为单页 PPT 精炼内容。
3. **端到端评估体系**：构建 PPT 大纲与内容质量的评估指标，结合人工评测与自动化指标进行系统评估。

- 要求原文
项目名称：PPT大纲智能生成与内容补全系统
项目方向与概述：基于LLM 与RAG 的PPT 大纲智能生成与内容深度补全方法研究，完成PPT 叙事结构自动生成与知识增强内容填充                  
项目核心目标：利用大语言模型将用户输入的简短主题或长文档，稳定转译为结构化的PPT — — —叙事骨架（章节页要点备注），并结合RAG 与DeepResearch 技术自动检索、筛选、浓缩外部知识，为每页PPT 补充高质量的文字、数据与论据，最终验证该方案在真实办公场景下的内容质量与可用性。                             
项目重点：
1. 大纲结构化生成：研究不同Prompt 策略（思维链、少样本示例等）及大纲Schema 约束（JSON Schema / 结构化输出）对大纲质量（层次合理性、逻辑连贯性、分页粒度）的影响，对比不同主流大模型（Qwen、GLM、DeepSeek 等）的生成稳定性。
2. 知识检索与内容补全：探索基于大纲节点的查询改写与多轮检索策略，研究如何将检索到的长文本浓缩为适合单页PPT 呈现的精炼内容（关键数据、核心观点、支撑论据），评估RAG 增强前后内容丰富度与准确性的差异。   
3. 端到端评估体系：构建针对PPT 大纲与内容质量的评估指标（结构合理性、信息密度、事实准确率等），通过人工评测与自动化指标相结合的方式进行系统性评估。
预期产出结果：一个可运行的PPT 大纲生成与内容补全原型系统 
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

## 3. 项目模块划分（Maven 多模块）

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

### 模块依赖关系

```
ppt-bootstrap
  ├── ppt-api → ppt-application → ppt-domain → ppt-common
  ├── ppt-infrastructure → ppt-domain
  └── ppt-evaluation → ppt-domain
```

---

## 4. 层次架构（六层架构）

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

### 关键领域对象

| 聚合根 | 核心字段 |
|--------|----------|
| `OutlineProject` | projectId, title, sourceType, sourceText, status, modelConfig, promptStrategy |
| `OutlineChapter` | chapterId, projectId, order, title, speakerNotes |
| `OutlinePage` | pageId, chapterId, order, headline, keyPoints[], contentStatus |
| `PageContent` | pageId, enrichedText, sourceCitations[], retrievalQueries[], tokenCount |
| `KnowledgeDocument` | docId, projectId, sourceType, originalText, embeddingStatus |
| `EvaluationReport` | reportId, projectId, outlineScore, contentScore, overallScore |

---

## 5. API 接口设计
详见[api-contract.md](./api-contract.md)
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

## 7. Prompt 策略设计

> **设计原则**：Prompt 模板存储在 DB `prompt_template` 表，通过 FreeMarker 渲染变量，Redis 缓存 10 分钟。所有 LLM 输出须通过 JSON Schema 校验，失败最多重试 2 次。

### 7.1 策略总览

| 策略 | 核心思路 | 适用场景 |
|------|----------|----------|
| **COT** | System Prompt 显式拆解推理步骤，强制模型逐步思考 | 复杂主题，需要逻辑严密的大纲 |
| **Few-Shot** | 提供 2-3 个高质量(输入→输出)示例，激活模式匹配 | 垂直领域，有成熟大纲范式 |
| **COT + Few-Shot** | 示例中包含可见的推理过程，兼具两者优势 | 高质量要求，首选策略 |

---

### 7.2 COT 策略 — 大纲生成 Prompt

**System Prompt（`outline_cot_system_{lang}.ftl`）：**
```
你是一位资深 PPT 叙事设计专家，擅长将复杂主题转化为清晰、有说服力的结构化演示大纲。

【输出格式要求】
- 必须严格输出合法 JSON，禁止输出任何解释性文字
- 章节数：3-10 个；每章页数：1-8 页；每页要点：1-6 条
- 每个要点须为独立的、可陈述的事实或论点，不超过 30 字

【思维链步骤 — 请在内部按以下步骤推理，但输出只含最终 JSON】
Step 1: 识别主题域与核心议题（是什么、为什么重要、给谁看）
Step 2: 提炼 3-5 个一级叙事主线，形成章节骨架
Step 3: 为每章规划 2-5 页，每页聚焦单一论点
Step 4: 为每页提炼 3-5 个具体、可量化的支撑要点
Step 5: 检查整体叙事弧度：是否有开篇→展开→高潮→结论的逻辑闭环

【JSON Schema】
{
  "chapters": [
    {
      "order": 1,
      "title": "章节标题",
      "speakerNotes": "本章演讲者备注，50字以内",
      "pages": [
        {
          "order": 1,
          "headline": "页面标题，15字以内",
          "keyPoints": ["要点1", "要点2", "要点3"]
        }
      ]
    }
  ]
}
```

**User Prompt（`outline_cot_user_{lang}.ftl`）：**
```
请为以下主题生成 PPT 大纲：

主题：${sourceText}
目标受众：${targetAudience}
目标页数：约 ${targetPageCount} 页
语言：${language}

请按 System Prompt 中的 JSON Schema 输出，不要包含任何额外文字。
```

---

### 7.3 Few-Shot 策略 — 大纲生成 Prompt

**System Prompt（`outline_few_shot_system_{lang}.ftl`）：**
```
你是一位资深 PPT 叙事设计专家。请参考以下示例的风格和结构，为用户的主题生成 PPT 大纲。

【输出格式要求】
- 必须严格输出合法 JSON，章节数：3-10，每章页数：1-8，每页要点：1-6 条

【示例 1】
输入：碳中和政策对企业的影响，目标受众：企业 CFO，目标页数：12
输出：
{
  "chapters": [
    { "order": 1, "title": "碳中和政策背景", "speakerNotes": "政策驱动力分析",
      "pages": [
        { "order": 1, "headline": "全球碳中和时间表", "keyPoints": ["《巴黎协定》2050年净零目标","中国2060年碳中和承诺","欧盟碳边境调节机制(CBAM)2026年全面实施"] },
        { "order": 2, "headline": "政策传导路径", "keyPoints": ["碳交易市场扩容","绿色金融监管趋严","供应链碳足迹强制披露"] }
      ]
    },
    { "order": 2, "title": "企业财务影响量化", "speakerNotes": "核心财务数据呈现",
      "pages": [
        { "order": 1, "headline": "碳成本直接冲击", "keyPoints": ["碳配额价格预测：2030年达200元/吨","高碳行业利润率平均压缩3-8%","CBAM对出口型企业额外税负"] }
      ]
    }
  ]
}

【示例 2】
输入：供应链数字化转型，目标受众：制造业 CTO，目标页数：10
输出：
{
  "chapters": [
    { "order": 1, "title": "数字化转型现状", "speakerNotes": "行业调研数据佐证",
      "pages": [
        { "order": 1, "headline": "全球供应链数字化成熟度", "keyPoints": ["Gartner：仅21%企业供应链达\"预测级\"成熟度","中国制造业数字化投入年增长28%","头部企业与尾部企业效率差距扩大至3倍"] }
      ]
    }
  ]
}
```

**User Prompt（`outline_few_shot_user_{lang}.ftl`）：**
```
请参考以上示例风格，为以下主题生成 PPT 大纲：

主题：${sourceText}
目标受众：${targetAudience}
目标页数：约 ${targetPageCount} 页
语言：${language}

输出要求：仅输出 JSON，不含任何解释。
```

---

### 7.4 COT + Few-Shot 策略

在 Few-Shot 示例中嵌入推理过程（注释形式），兼具两者优势：

```
【示例（含推理过程）】
输入：人工智能在医疗领域的应用，目标受众：医院管理层，目标页数：15

// Step1: 主题域=医疗AI，核心议题=技术落地与风险，受众=决策者关注ROI与合规
// Step2: 叙事主线=现状→技术→场景→挑战→战略
// Step3-4: 每章3页，聚焦可量化数据与案例
输出：{ ... }  // 与 Few-Shot 格式相同
```

---

### 7.5 RAG 辅助 Prompt

**查询改写 Prompt（`query_rewriting.ftl`）：**
```
你是信息检索专家。针对以下 PPT 页面标题，生成 ${queryCount} 个语义不同但主题相关的检索查询，
用于从知识库中检索相关内容。

页面标题：${pageHeadline}
要点提示：${keyPoints}
目标受众：${targetAudience}

要求：
1. 每个查询从不同角度切入（数据、案例、原理、对比、趋势）
2. 每个查询 10-25 字，不含问号
3. 仅输出 JSON 数组，例如：["查询1", "查询2", "查询3"]
```

**HyDE 假设文档 Prompt（`hyde_generation.ftl`）：**
```
请为以下 PPT 页面撰写一段理想的参考资料段落（150-200字），
该段落应包含该页面所需的核心数据、案例或原理，语言专业、信息密度高。

页面标题：${pageHeadline}
关键要点：${keyPoints}

仅输出段落文本，不含标题和解释。
```

**内容浓缩 Prompt（`content_condensation.ftl`）：**
```
你是 PPT 内容撰写专家。请根据以下检索到的参考资料，为 PPT 单页提炼精炼内容。

【PPT 页面信息】
标题：${pageHeadline}
关键要点：${keyPoints}
目标受众：${targetAudience}

【参考资料（已按相关性排序）】
${retrievedChunks}

【输出要求】
1. 扩写每个要点为 2-3 句话，引入具体数据、案例或权威来源
2. 总字数控制在 200-350 字
3. 标注引用来源（格式：[来源N]）
4. 输出 JSON：
{
  "enrichedText": "完整扩写文本",
  "citations": [
    { "index": 1, "source": "来源标题或URL片段", "chunkId": "chunk-uuid" }
  ]
}
```

---

### 7.6 LLM Judge Prompt（评估用）

**事实准确性 Judge（`judge_factual_accuracy.ftl`）：**
```
你是严格的事实核查专家。请评估以下 PPT 页面内容与参考来源的事实一致性。

【PPT 页面内容】
${enrichedText}

【参考来源】
${sourceCitations}

评分标准（0-100）：
- 90-100：所有事实与来源完全吻合
- 70-89：少量细节出入，无重大错误
- 50-69：存在可察觉的事实错误但不影响核心论点
- 0-49：存在严重事实错误

输出 JSON：{"score": 85, "issues": ["问题描述1"], "explanation": "整体评估说明"}
```

**叙事流畅度 Judge（`judge_narrative_flow.ftl`）：**
```
你是 PPT 演示设计专家。请评估以下大纲的整体叙事流畅度。

【大纲结构】
${outlineStructure}

评分维度：
1. 逻辑递进性：各章节是否有清晰的因果或时间递进关系
2. 过渡自然性：章节间转场是否流畅
3. 叙事完整性：是否有开篇、展开、结论的完整弧度

输出 JSON：{"score": 78, "strengths": ["优点"], "weaknesses": ["不足"], "suggestion": "改进建议"}
```

---

### 7.7 JSON Schema 校验规则

LLM 输出须通过以下 JSON Schema 校验（LangChain4j AiServices 自动反序列化 + 失败重试）：

```json
{
  "$schema": "http://json-schema.org/draft-07/schema#",
  "type": "object",
  "required": ["chapters"],
  "properties": {
    "chapters": {
      "type": "array", "minItems": 3, "maxItems": 10,
      "items": {
        "type": "object",
        "required": ["order", "title", "pages"],
        "properties": {
          "order":        { "type": "integer", "minimum": 1 },
          "title":        { "type": "string",  "maxLength": 30 },
          "speakerNotes": { "type": "string",  "maxLength": 100 },
          "pages": {
            "type": "array", "minItems": 1, "maxItems": 8,
            "items": {
              "type": "object",
              "required": ["order", "headline", "keyPoints"],
              "properties": {
                "order":     { "type": "integer", "minimum": 1 },
                "headline":  { "type": "string",  "maxLength": 30 },
                "keyPoints": { "type": "array", "minItems": 1, "maxItems": 6,
                               "items": { "type": "string", "maxLength": 60 } }
              }
            }
          }
        }
      }
    }
  }
}
```

---

## 8. RAG 检索策略对比

| 策略 | 实现逻辑 | 适用场景 |
|------|----------|----------|
| `SINGLE_QUERY` | embed(headline) → top-K | 基线策略，快速 |
| `MULTI_QUERY` | LLM 改写 3-5 个查询 → 各自检索 → RRF 重排合并 | 提升召回率 |
| `HYDE` | LLM 生成"假设理想段落" → embed 该段落 → 检索 | 提升语义匹配精度 |

---

## 9. 评估指标体系

| 指标 | 粒度 | 计算方式 | 权重 |
|------|------|----------|------|
| 结构合理性 | 大纲级 | 规则：章节数[3-10]，每章页数[1-8]，要点数≤6 | 20% |
| 信息密度 | 页面级 | Token 数/目标 Token 数比值 | 15% |
| 关键词覆盖率 | 大纲级 | TF-IDF Top-20 词在大纲中的覆盖比例 | 20% |
| 连贯性 | 大纲级 | 相邻页标题 Embedding 余弦相似度分布 | 15% |
| 事实准确性 | 页面级 | LLM Judge：内容与引用来源的事实一致性 | 20% |
| 叙事流畅度 | 大纲级 | LLM Judge：整体叙事逻辑性 | 10% |

---

## 10. Redis 缓存设计

| Key 模式 | 类型 | TTL | 用途 |
|---------|------|-----|------|
| `job:{jobId}:progress` | Hash | 1h | 异步任务进度快速查询 |
| `project:{projectId}:outline` | String (JSON) | 30min | 大纲缓存 |
| `prompt:template:{genType}:{strategy}:{lang}` | String | 10min | Prompt 模板缓存 |
| `model:config:active` | Hash | 无 | 当前活跃模型配置 |
| `eval:report:{projectId}:latest` | String | 15min | 最新评估报告缓存 |
| `ratelimit:{provider}` | Counter | 1min | LLM API 限流 |

---

## 11. Milvus 向量集合设计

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

## 12. 开发阶段计划

### Phase 0 — 基础设施搭建（第 1 周）

**目标**：骨架项目可启动，所有依赖服务就绪

- [ ] 初始化 Maven 多模块项目（6 个模块）
- [ ] 编写 `docker-compose.yml`（MySQL 8.0、Redis 7、Milvus 2.4）
- [ ] 执行全量 DDL（通过 Flyway V1-V8 迁移脚本）
- [ ] 接入 LangChain4j，完成 DeepSeek 模型 smoke test
- [ ] `GET /actuator/health` 返回 UP

**里程碑**：`POST /api/v1/models/test` 成功调用 DeepSeek 返回响应

---

### Phase 1 — 大纲生成 MVP（第 2-3 周）

**目标**：端到端大纲生成，CoT 策略，DeepSeek，持久化并 SSE 推流

- [ ] `OutlineGenerationDomainService`：CoT Prompt 组装 + JSON Schema 校验 + 重试
- [ ] `LangChain4jLlmAdapter`：AiServices 结构化输出
- [ ] `OutlineApplicationService` + `OutlineController` + SSE 端点
- [ ] 持久化到 `ppt_chapter` / `ppt_page` / `generation_history`
- [ ] Vue 3 大纲树组件（或 Thymeleaf 原型）

**里程碑**：输入"人工智能在医疗领域的应用"，30 秒内生成 5 章 15 页结构化大纲

---

### Phase 2 — 多模型多策略对比（第 4 周）

**目标**：3 模型 × 3 策略 = 9 种变体，对比 API 可用

- [ ] 接入 GLM / Qwen 适配 Bean
- [ ] 实现 Few-Shot / CoT+Few-Shot Prompt 组装；DB 中预置 3 个领域示例
- [ ] `POST /outlines/compare` 并行生成 9 变体，存入 `model_comparison`
- [ ] 前端展示对比表格

**里程碑**：同一主题的 9 变体对比报告可查看

---

### Phase 3 — 文档索引与 RAG 内容补全（第 5-6 周）

**目标**：上传文档 → Milvus 索引 → 所有页面内容补全

- [ ] 文档分块：RecursiveCharacterTextSplitter
- [ ] LangChain4j EmbeddingModel 接入（Qwen text-embedding-v3）
- [ ] Milvus MilvusEmbeddingStore 写入
- [ ] `SINGLE_QUERY` 检索策略
- [ ] `ContentCondensationService`：检索结果浓缩为单页文本
- [ ] 持久化 `ppt_page_content` / `knowledge_chunk` / `retrieval_log`

**里程碑**：上传 5000 字领域报告，15 页大纲在 3 分钟内全部完成内容补全并附带引用来源

---

### Phase 4 — 高级检索策略（第 7 周）

**目标**：MULTI_QUERY / HYDE 策略，网络搜索增强

- [ ] `QueryRewritingService`：LLM 生成 3-5 个查询变体
- [ ] `MULTI_QUERY` 策略：RRF 重排合并
- [ ] `HYDE` 策略：假设文档 Embedding
- [ ] SerpAPI / Bing 适配器
- [ ] 三种策略 A/B 对比记录到 `retrieval_log`

**里程碑**：MULTI_QUERY vs SINGLE_QUERY，信息密度评分可量化提升

---

### Phase 5 — 评估系统（第 8 周）

**目标**：6 维度评估，支持 LLM Judge，可视化报告

- [ ] `StructuralRationalityScorer`（规则）
- [ ] `InfoDensityScorer`（统计）
- [ ] `KeywordCoverageScorer`（TF-IDF）
- [ ] `CoherenceScorer`（Embedding 余弦）
- [ ] `FactualAccuracyScorer` + `NarrativeFlowScorer`（LLM Judge）
- [ ] `EvaluationOrchestrator` 并行执行 + 加权汇总
- [ ] Vue 3 雷达图 + 页面维度热力图

**里程碑**：单项目评估报告含 6 维度分数及 LLM 解释；5 项目基准测试 5 分钟内完成

---

### Phase 6 — 优化、测试与验证（第 9-10 周）

**目标**：系统可用，数据可用于研究报告

- [ ] Redis 缓存优化（模板、大纲、评估）
- [ ] Micrometer 指标：LLM 延迟直方图、Token 用量计数器
- [ ] 大纲导出：JSON / Markdown
- [ ] 集成测试（JUnit 5 + Testcontainers）
- [ ] 3 个真实业务领域端到端测试：医疗 AI / 碳中和政策 / 供应链数字化
- [ ] 整理模型对比、检索策略对比实验数据

**里程碑**：完整 Demo，从主题输入到含评估的补全大纲，3 分钟内全程展示

---

## 13. 关键文件路径（待创建）

```
ppt-bootstrap/
  src/main/resources/
    application.yml                          # 主配置
    db/migration/V1__init_schema.sql         # DDL（即 schema.sql）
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

claude --resume 3e72ba44-3612-41d4-a6c3-95eaac6b1997 
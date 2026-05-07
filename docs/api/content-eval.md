# API — RAG 内容补全 & 评估系统

> 导航：[READ-AI.md](../../READ-AI.md) | [common.md](./common.md) | [project-outline.md](./project-outline.md)
>
> **前置阅读**：通用响应格式、错误码、SSE格式见 [common.md](./common.md)；相关Prompt见 [prompts/rag.md](../prompts/rag.md)

Base Path: `/api/v1`

---

## 1. RAG 内容补全

### 接口列表

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects/{projectId}/content/enrich` | 触发全量内容补全（异步） |
| `POST` | `/projects/{projectId}/content/enrich/page/{pageId}` | 补全单页内容 |
| `GET` | `/projects/{projectId}/content/enrich/status` | 查询补全任务进度 |
| `GET` | `/projects/{projectId}/content/enrich/stream` | SSE 订阅补全进度 |
| `PUT` | `/projects/{projectId}/pages/{pageId}/content` | 手动编辑页面内容 |

---

### POST /projects/{projectId}/content/enrich — 触发全量补全

**Request Body：**
```json
{
  "retrievalStrategy": "MULTI_QUERY",
  "queryRewriteEnabled": true,
  "maxChunksPerPage": 5,
  "similarityThreshold": 0.7,
  "webSearchEnabled": true,
  "webSearchEngine": "SERPAPI",
  "condensationModelId": "deepseek-chat"
}
```

**字段说明：**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `retrievalStrategy` | String | 否 | `SINGLE_QUERY`（默认）\| `MULTI_QUERY` \| `HYDE` |
| `queryRewriteEnabled` | Boolean | 否 | 是否启用查询改写，默认true |
| `maxChunksPerPage` | Int | 否 | 每页最多取K个chunks，默认5 |
| `similarityThreshold` | Float | 否 | 相似度过滤阈值，默认0.7 |
| `webSearchEnabled` | Boolean | 否 | 是否启用网络搜索补充，默认false |
| `webSearchEngine` | String | 否 | `SERPAPI` \| `BING` |
| `condensationModelId` | String | 否 | 内容浓缩使用的模型，默认使用项目默认模型 |

**Response（202 Accepted）：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "jobId": "job-enrich-001",
    "status": "QUEUED",
    "totalPages": 15,
    "streamUrl": "/api/v1/projects/{projectId}/content/enrich/stream?jobId=job-enrich-001"
  },
  "traceId": "abc123"
}
```

---

### GET /projects/{projectId}/content/enrich/status — 查询进度

**Query Params：** `jobId=job-enrich-001`

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "jobId": "job-enrich-001",
    "status": "RUNNING",
    "totalPages": 15,
    "completedPages": 9,
    "failedPages": 0,
    "progress": 60,
    "currentPage": "AI影像诊断的精度挑战",
    "estimatedRemainingSeconds": 40
  },
  "traceId": "abc123"
}
```

---

### PUT /projects/{projectId}/pages/{pageId}/content — 手动编辑内容

**Request Body：**
```json
{
  "enrichedText": "手动编辑的页面内容...",
  "citations": [
    { "index": 1, "source": "McKinsey AI Report 2024", "chunkId": "chunk-uuid" }
  ]
}
```

**Response：** `{"code": 0, "message": "ok", "data": null, "traceId": "abc123"}`

---

## 2. 知识文档管理

### 接口列表

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/knowledge/documents` | 上传文档（触发RAG索引） |
| `GET` | `/knowledge/documents` | 查询已索引文档列表 |
| `GET` | `/knowledge/documents/{docId}` | 获取文档详情及索引状态 |
| `DELETE` | `/knowledge/documents/{docId}` | 删除文档及向量 |
| `POST` | `/knowledge/search` | 临时语义搜索（调试用） |

---

### POST /knowledge/documents — 上传文档

**Request：** `multipart/form-data`

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `file` | File | 是 | PDF/TXT/MD 文件，最大 50MB |
| `scope` | String | 否 | `GLOBAL`（默认，全项目共享）\| `PROJECT`（项目私有） |
| `projectId` | String | scope=PROJECT 时必填 | 项目 ID |
| `description` | String | 否 | 文档描述 |

**Response（202 Accepted，异步索引）：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "docId": "doc-uuid",
    "fileName": "ai_healthcare_report.pdf",
    "scope": "GLOBAL",
    "status": "INDEXING",
    "chunkCount": 0,
    "createdAt": "2026-04-26T10:00:00Z"
  },
  "traceId": "abc123"
}
```

> 索引完成后 `status` 变为 `DONE`，`chunkCount` 更新为实际分块数。

---

### GET /knowledge/documents — 查询文档列表

**Query Params：** `page=0&size=20&scope=GLOBAL&projectId=xxx&status=DONE`

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "total": 8,
    "items": [
      {
        "docId": "doc-uuid",
        "fileName": "ai_healthcare_report.pdf",
        "scope": "GLOBAL",
        "status": "DONE",
        "chunkCount": 47,
        "charCount": 23450,
        "embeddingModel": "text-embedding-v3",
        "createdAt": "2026-04-26T10:00:00Z"
      }
    ]
  },
  "traceId": "abc123"
}
```

---

### POST /knowledge/search — 调试用语义搜索

**Request Body：**
```json
{
  "query": "AI 影像诊断精度提升方法",
  "topK": 5,
  "projectId": "project-uuid",
  "scope": "GLOBAL"
}
```

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "results": [
      {
        "chunkId": "chunk-uuid",
        "docId": "doc-uuid",
        "fileName": "ai_healthcare_report.pdf",
        "chunkText": "深度学习模型在胸部X光诊断中达到了...",
        "score": 0.923,
        "chunkIndex": 12
      }
    ]
  },
  "traceId": "abc123"
}
```

---

## 3. 评估系统

### 接口列表

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects/{projectId}/evaluate` | 触发完整评估（异步） |
| `GET` | `/projects/{projectId}/evaluate/reports` | 查询评估报告列表 |
| `GET` | `/projects/{projectId}/evaluate/reports/{reportId}` | 获取评估报告详情 |
| `POST` | `/evaluate/benchmark` | 批量多项目基准测试 |
| `GET` | `/evaluate/metrics` | 获取所有可用评估指标定义 |

---

### POST /projects/{projectId}/evaluate — 触发评估

**Request Body：**
```json
{
  "metrics": ["ALL"],
  "llmJudgeModel": "DEEPSEEK",
  "weights": {
    "structuralRationality": 0.20,
    "infoDensity": 0.15,
    "keywordCoverage": 0.20,
    "coherence": 0.15,
    "factualAccuracy": 0.20,
    "narrativeFlow": 0.10
  }
}
```

> `metrics` 可传 `["ALL"]` 或指定子集，如 `["STRUCTURAL_RATIONALITY", "FACTUAL_ACCURACY"]`

**Response（202 Accepted）：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "jobId": "job-eval-001",
    "status": "QUEUED"
  },
  "traceId": "abc123"
}
```

---

### GET /projects/{projectId}/evaluate/reports/{reportId} — 报告详情

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "reportId": "report-uuid",
    "projectId": "project-uuid",
    "overallScore": 82.5,
    "outlineScore": 85.0,
    "contentScore": 80.0,
    "metrics": {
      "structuralRationality": {
        "score": 90,
        "detail": "章节数5个合理，每章页数3均匀，要点数未超过4条"
      },
      "infoDensity": {
        "score": 78,
        "detail": "平均每页 210 tokens，目标 250 tokens，略低"
      },
      "keywordCoverage": {
        "score": 85,
        "detail": "TF-IDF Top-20 词覆盖 17/20"
      },
      "coherence": {
        "score": 88,
        "detail": "相邻页标题 cosine 相似度平均 0.76，连贯性良好"
      },
      "factualAccuracy": {
        "score": 80,
        "detail": "LLM Judge: 2 页存在轻微事实偏差，引用数据年份有误"
      },
      "narrativeFlow": {
        "score": 75,
        "detail": "LLM Judge: 第3-4章过渡略显突兀，建议增加承上启下语句"
      }
    },
    "pageScores": [
      {
        "pageId": "pg-001",
        "headline": "AI 医疗的崛起",
        "infoDensity": 82,
        "factualAccuracy": 90
      }
    ],
    "generatedAt": "2026-04-26T10:30:00Z"
  },
  "traceId": "abc123"
}
```

---

### POST /evaluate/benchmark — 批量基准测试

**Request Body：**
```json
{
  "projectIds": ["proj-001", "proj-002", "proj-003"],
  "metrics": ["ALL"],
  "llmJudgeModel": "DEEPSEEK"
}
```

**Response（202 Accepted）：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "benchmarkId": "bench-uuid",
    "totalProjects": 3,
    "jobIds": ["job-eval-001", "job-eval-002", "job-eval-003"]
  },
  "traceId": "abc123"
}
```

---

### GET /evaluate/metrics — 可用指标定义

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": [
    {
      "name": "STRUCTURAL_RATIONALITY",
      "displayName": "结构合理性",
      "granularity": "OUTLINE",
      "method": "RULE",
      "weight": 0.20,
      "description": "规则校验：章节数[3-10]，每章页数[1-8]，要点数≤6"
    },
    {
      "name": "FACTUAL_ACCURACY",
      "displayName": "事实准确性",
      "granularity": "PAGE",
      "method": "LLM_JUDGE",
      "weight": 0.20,
      "description": "LLM Judge评估内容与引用来源的事实一致性"
    }
  ],
  "traceId": "abc123"
}
```

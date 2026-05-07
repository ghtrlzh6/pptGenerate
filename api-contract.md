## api 接口设计
Base Path: `/api/v1`

### 5.0 通用约定

**统一响应信封：**
```json
{
  "code": 0,
  "message": "ok",
  "data": { ... },
  "traceId": "uuid"
}
```

**错误响应（HTTP 4xx/5xx）：**
```json
{
  "code": 40001,
  "message": "sourceText must not be blank",
  "data": null,
  "traceId": "uuid"
}
```

| 业务错误码 | 含义 |
|-----------|------|
| `40001` | 参数校验失败 |
| `40401` | 项目不存在 |
| `40402` | 大纲未生成 |
| `42901` | LLM API 限流 |
| `50001` | LLM 调用失败 |
| `50002` | 向量库写入失败 |

**SSE 事件格式（所有流式端点通用）：**
```
event: OUTLINE_PROGRESS
data: {"jobId":"uuid","stage":"GENERATING","progress":60,"message":"正在生成第3章..."}

event: OUTLINE_DONE
data: {"jobId":"uuid","stage":"DONE","outlineId":"uuid"}

event: OUTLINE_ERROR
data: {"jobId":"uuid","stage":"ERROR","errorCode":50001,"message":"LLM调用超时"}
```

> `stage` 枚举：`QUEUED | GENERATING | VALIDATING | PERSISTING | DONE | ERROR`

### 5.1 项目管理

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects` | 创建新项目 |
| `GET` | `/projects` | 分页查询项目列表 |
| `GET` | `/projects/{projectId}` | 获取项目详情 |
| `PUT` | `/projects/{projectId}` | 更新项目配置 |
| `DELETE` | `/projects/{projectId}` | 软删除项目 |
| `GET` | `/projects/{projectId}/export` | 导出大纲（JSON/Markdown） |

**`POST /projects` Request Body：**
```json
{
  "title": "人工智能在医疗领域的应用",
  "sourceType": "TOPIC",
  "sourceText": "探讨AI在影像诊断、药物研发、手术机器人三大方向的现状与挑战",
  "targetPageCount": 15,
  "targetAudience": "企业管理层",
  "language": "ZH",
  "modelConfig": {
    "provider": "DEEPSEEK",
    "modelId": "deepseek-chat",
    "temperature": 0.7,
    "maxTokens": 4096
  },
  "promptStrategy": "COT"
}
```

**`POST /projects` Response（201 Created）：**
```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "projectId": "550e8400-e29b-41d4-a716-446655440000",
    "title": "人工智能在医疗领域的应用",
    "status": "CREATED",
    "createdAt": "2026-04-26T10:00:00Z"
  },
  "traceId": "abc123"
}
```

**`GET /projects` Query Params：** `page=0&size=10&keyword=医疗&sortBy=createdAt&order=DESC`

**`GET /projects/{projectId}` Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "projectId": "550e8400-e29b-41d4-a716-446655440000",
    "title": "人工智能在医疗领域的应用",
    "status": "OUTLINE_DONE",
    "sourceType": "TOPIC",
    "sourceText": "探讨AI在影像诊断...",
    "modelConfig": { "provider": "DEEPSEEK", "modelId": "deepseek-chat" },
    "promptStrategy": "COT",
    "createdAt": "2026-04-26T10:00:00Z",
    "updatedAt": "2026-04-26T10:05:00Z"
  },
  "traceId": "abc123"
}
```

> `status` 枚举：`CREATED | OUTLINE_GENERATING | OUTLINE_DONE | CONTENT_ENRICHING | CONTENT_DONE | EVALUATING | EVALUATED | FAILED`

**`GET /projects/{projectId}/export` Query Params：** `format=JSON|MARKDOWN`

### 5.2 大纲生成（研究重点一）

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects/{projectId}/outlines/generate` | 触发大纲生成 |
| `GET` | `/projects/{projectId}/outlines/generate/stream` | SSE 流式生成进度 |
| `GET` | `/projects/{projectId}/outlines` | 获取当前大纲 |
| `PUT` | `/projects/{projectId}/outlines` | 手动编辑保存大纲 |
| `POST` | `/projects/{projectId}/outlines/regenerate-chapter/{chapterId}` | 重新生成单章节 |
| `POST` | `/outlines/compare` | 多模型/多策略大纲对比 |

**`POST /projects/{projectId}/outlines/generate` Request Body：**
```json
{
  "sourceText": "用户输入的主题或文档内容",
  "sourceType": "TOPIC | DOCUMENT",
  "promptStrategy": "COT | FEW_SHOT | COT_FEW_SHOT",
  "modelProvider": "QWEN | GLM | DEEPSEEK",
  "modelId": "deepseek-chat",
  "targetPageCount": 15,
  "targetAudience": "企业管理层",
  "language": "ZH"
}
```

**`POST /projects/{projectId}/outlines/generate` Response（202 Accepted）：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "jobId": "job-uuid-001",
    "status": "QUEUED",
    "streamUrl": "/api/v1/projects/{projectId}/outlines/generate/stream?jobId=job-uuid-001"
  },
  "traceId": "abc123"
}
```

**`GET /projects/{projectId}/outlines` Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "outlineId": "outline-uuid",
    "projectId": "project-uuid",
    "promptStrategy": "COT",
    "modelProvider": "DEEPSEEK",
    "generatedAt": "2026-04-26T10:05:00Z",
    "chapters": [
      {
        "chapterId": "ch-001",
        "order": 1,
        "title": "AI 医疗概述",
        "speakerNotes": "本章介绍 AI 医疗背景与发展趋势",
        "pages": [
          {
            "pageId": "pg-001",
            "order": 1,
            "headline": "AI 医疗的崛起",
            "keyPoints": [
              "全球 AI 医疗市场规模预计 2030 年达 1880 亿美元",
              "FDA 已批准超过 500 个 AI 医疗设备",
              "三大核心应用：影像诊断、药物研发、手术机器人"
            ],
            "contentStatus": "PENDING"
          }
        ]
      }
    ]
  },
  "traceId": "abc123"
}
```

**`POST /outlines/compare` Request Body：**
```json
{
  "projectId": "project-uuid",
  "variants": [
    { "modelProvider": "DEEPSEEK", "modelId": "deepseek-chat", "promptStrategy": "COT" },
    { "modelProvider": "QWEN",     "modelId": "qwen-plus",    "promptStrategy": "FEW_SHOT" },
    { "modelProvider": "GLM",      "modelId": "glm-4",        "promptStrategy": "COT_FEW_SHOT" }
  ]
}
```

### 5.3 知识检索与内容补全（研究重点二）

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects/{projectId}/content/enrich` | 触发全量内容补全（异步） |
| `POST` | `/projects/{projectId}/content/enrich/page/{pageId}` | 补全单页内容 |
| `GET` | `/projects/{projectId}/content/enrich/status` | 查询补全任务进度 |
| `GET` | `/projects/{projectId}/content/enrich/stream` | SSE 流式补全进度 |
| `PUT` | `/projects/{projectId}/pages/{pageId}/content` | 手动编辑页面内容 |
| `POST` | `/knowledge/documents` | 上传文档（RAG 索引） |
| `GET` | `/knowledge/documents` | 查询已索引文档列表 |
| `DELETE` | `/knowledge/documents/{docId}` | 删除文档及向量 |
| `POST` | `/knowledge/search` | 临时语义搜索（调试用） |

**`POST /projects/{projectId}/content/enrich` Request Body：**
```json
{
  "retrievalStrategy": "SINGLE_QUERY | MULTI_QUERY | HYDE",
  "queryRewriteEnabled": true,
  "maxChunksPerPage": 5,
  "webSearchEnabled": true,
  "webSearchEngine": "SERPAPI | BING"
}
```

**`POST /projects/{projectId}/content/enrich` Response（202 Accepted）：**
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

**`GET /projects/{projectId}/content/enrich/status` Response：**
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
    "estimatedRemainingSeconds": 40
  },
  "traceId": "abc123"
}
```

**`POST /knowledge/documents` Request：** `multipart/form-data`

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `file` | File | 是 | PDF/TXT/MD 文件，最大 50MB |
| `scope` | String | 否 | `GLOBAL`（默认）或 `PROJECT` |
| `projectId` | String | scope=PROJECT 时必填 | 项目 ID |
| `description` | String | 否 | 文档描述 |

**`POST /knowledge/documents` Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "docId": "doc-uuid",
    "fileName": "ai_healthcare_report.pdf",
    "status": "INDEXING",
    "chunkCount": 0,
    "createdAt": "2026-04-26T10:00:00Z"
  },
  "traceId": "abc123"
}
```

**`POST /knowledge/search` Request Body（调试用）：**
```json
{
  "query": "AI 影像诊断精度",
  "topK": 5,
  "projectId": "project-uuid"
}
```

### 5.4 评估系统（研究重点三）

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects/{projectId}/evaluate` | 触发完整评估 |
| `GET` | `/projects/{projectId}/evaluate/reports` | 查询评估报告列表 |
| `GET` | `/projects/{projectId}/evaluate/reports/{reportId}` | 获取评估报告详情 |
| `POST` | `/evaluate/benchmark` | 批量多项目基准测试 |
| `GET` | `/evaluate/metrics` | 获取所有可用评估指标定义 |

**`POST /projects/{projectId}/evaluate` Request Body：**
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

**`GET /projects/{projectId}/evaluate/reports/{reportId}` Response：**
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
      "structuralRationality": { "score": 90, "detail": "章节数合理，每章页数均均，要点数未超耔4" },
      "infoDensity":           { "score": 78, "detail": "平均每页 210 tokens，目标 250 tokens" },
      "keywordCoverage":       { "score": 85, "detail": "TF-IDF Top-20 词覆盖 17/20" },
      "coherence":             { "score": 88, "detail": "相邻页标题 cosine 平均 0.76" },
      "factualAccuracy":       { "score": 80, "detail": "LLM Judge: 2 页存在轻微事实偏差" },
      "narrativeFlow":         { "score": 75, "detail": "LLM Judge: 第3-4章过渡略显突应" }
    },
    "pageScores": [
      { "pageId": "pg-001", "infoDensity": 82, "factualAccuracy": 90 }
    ],
    "generatedAt": "2026-04-26T10:30:00Z"
  },
  "traceId": "abc123"
}
```

### 5.5 模型管理

| Method | Path | 说明 |
|--------|------|------|
| `GET` | `/models` | 查询已配置的 LLM 模型列表 |
| `POST` | `/models/test` | 测试 LLM 连通性 |
| `PUT` | `/models/{modelId}/default` | 设为默认模型 |

### 5.6 系统接口

| Path | 说明 |
|------|------|
| `GET /actuator/health` | 健康检查 |
| `GET /v3/api-docs` | OpenAPI 3.1 JSON |
| `GET /swagger-ui.html` | Swagger UI |

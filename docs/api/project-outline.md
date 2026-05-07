# API — 项目管理 & 大纲生成

> 导航：[READ-AI.md](../../READ-AI.md) | [common.md](./common.md) | [content-eval.md](./content-eval.md)
>
> **前置阅读**：所有接口的通用响应格式、错误码、SSE事件格式见 [common.md](./common.md)

Base Path: `/api/v1`

---

## 1. 项目管理

### 接口列表

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects` | 创建新项目 |
| `GET` | `/projects` | 分页查询项目列表 |
| `GET` | `/projects/{projectId}` | 获取项目详情 |
| `PUT` | `/projects/{projectId}` | 更新项目配置 |
| `DELETE` | `/projects/{projectId}` | 软删除项目 |
| `GET` | `/projects/{projectId}/export` | 导出大纲（JSON/Markdown） |

---

### POST /projects — 创建项目

**Request Body：**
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

**字段说明：**

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `title` | String | 是 | 项目标题，≤255字 |
| `sourceType` | String | 是 | `TOPIC`（简短主题）\| `DOCUMENT`（长文档） |
| `sourceText` | String | 是 | 主题描述或完整文档内容 |
| `targetPageCount` | Int | 否 | 期望页数，默认15 |
| `targetAudience` | String | 否 | 目标受众，用于Prompt渲染 |
| `language` | String | 否 | `ZH`（默认）\| `EN` |
| `modelConfig.provider` | String | 是 | `DEEPSEEK` \| `QWEN` \| `GLM` |
| `modelConfig.modelId` | String | 是 | 模型版本，如 `deepseek-chat` |
| `modelConfig.temperature` | Float | 否 | 默认0.7，范围[0,1] |
| `promptStrategy` | String | 否 | `COT`（默认）\| `FEW_SHOT` \| `COT_FEW_SHOT` |

**Response（201 Created）：**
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

---

### GET /projects — 分页查询

**Query Params：** `page=0&size=10&keyword=医疗&sortBy=createdAt&order=DESC`

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "total": 42,
    "page": 0,
    "size": 10,
    "items": [
      {
        "projectId": "550e8400-e29b-41d4-a716-446655440000",
        "title": "人工智能在医疗领域的应用",
        "status": "OUTLINE_DONE",
        "modelProvider": "DEEPSEEK",
        "promptStrategy": "COT",
        "createdAt": "2026-04-26T10:00:00Z"
      }
    ]
  },
  "traceId": "abc123"
}
```

---

### GET /projects/{projectId} — 项目详情

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "projectId": "550e8400-e29b-41d4-a716-446655440000",
    "title": "人工智能在医疗领域的应用",
    "status": "OUTLINE_DONE",
    "sourceType": "TOPIC",
    "sourceText": "探讨AI在影像诊断...",
    "targetPageCount": 15,
    "targetAudience": "企业管理层",
    "language": "ZH",
    "modelConfig": {
      "provider": "DEEPSEEK",
      "modelId": "deepseek-chat",
      "temperature": 0.7
    },
    "promptStrategy": "COT",
    "createdAt": "2026-04-26T10:00:00Z",
    "updatedAt": "2026-04-26T10:05:00Z"
  },
  "traceId": "abc123"
}
```

**`status` 枚举：**

| 值 | 说明 |
|----|------|
| `CREATED` | 项目已创建，待触发生成 |
| `OUTLINE_GENERATING` | 大纲生成中 |
| `OUTLINE_DONE` | 大纲已生成 |
| `CONTENT_ENRICHING` | RAG内容补全中 |
| `CONTENT_DONE` | 内容补全完成 |
| `EVALUATING` | 评估中 |
| `EVALUATED` | 评估完成 |
| `FAILED` | 任意阶段失败 |

---

### GET /projects/{projectId}/export — 导出大纲

**Query Params：** `format=JSON|MARKDOWN`

**Response（format=MARKDOWN）：** `Content-Type: text/markdown`，直接返回 Markdown 文本

**Response（format=JSON）：** 返回大纲 JSON 结构（同 `GET /projects/{projectId}/outlines` 的 `data` 字段）

---

## 2. 大纲生成

### 接口列表

| Method | Path | 说明 |
|--------|------|------|
| `POST` | `/projects/{projectId}/outlines/generate` | 触发大纲生成（异步） |
| `GET` | `/projects/{projectId}/outlines/generate/stream` | SSE 订阅生成进度 |
| `GET` | `/projects/{projectId}/outlines` | 获取当前大纲 |
| `PUT` | `/projects/{projectId}/outlines` | 手动编辑保存大纲 |
| `POST` | `/projects/{projectId}/outlines/regenerate-chapter/{chapterId}` | 重新生成单章节 |
| `POST` | `/outlines/compare` | 多模型/多策略并行对比 |

---

### POST /projects/{projectId}/outlines/generate — 触发生成

**Request Body：**
```json
{
  "promptStrategy": "COT",
  "modelProvider": "DEEPSEEK",
  "modelId": "deepseek-chat",
  "targetPageCount": 15,
  "targetAudience": "企业管理层"
}
```

> 所有字段均可覆盖创建项目时的配置，不传则使用项目默认值。

**Response（202 Accepted）：**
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

---

### GET /projects/{projectId}/outlines — 获取大纲

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "outlineId": "outline-uuid",
    "projectId": "project-uuid",
    "promptStrategy": "COT",
    "modelProvider": "DEEPSEEK",
    "modelId": "deepseek-chat",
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

---

### PUT /projects/{projectId}/outlines — 手动编辑

**Request Body：** 与上方 `GET` Response 中 `data` 结构相同，直接提交修改后的完整大纲 JSON。

**Response：** `{"code": 0, "message": "ok", "data": null, "traceId": "abc123"}`

---

### POST /outlines/compare — 多模型/多策略对比

**Request Body：**
```json
{
  "projectId": "project-uuid",
  "variants": [
    { "modelProvider": "DEEPSEEK", "modelId": "deepseek-chat", "promptStrategy": "COT" },
    { "modelProvider": "DEEPSEEK", "modelId": "deepseek-chat", "promptStrategy": "FEW_SHOT" },
    { "modelProvider": "DEEPSEEK", "modelId": "deepseek-chat", "promptStrategy": "COT_FEW_SHOT" },
    { "modelProvider": "QWEN",     "modelId": "qwen-plus",     "promptStrategy": "COT" },
    { "modelProvider": "QWEN",     "modelId": "qwen-plus",     "promptStrategy": "FEW_SHOT" },
    { "modelProvider": "QWEN",     "modelId": "qwen-plus",     "promptStrategy": "COT_FEW_SHOT" },
    { "modelProvider": "GLM",      "modelId": "glm-4",         "promptStrategy": "COT" },
    { "modelProvider": "GLM",      "modelId": "glm-4",         "promptStrategy": "FEW_SHOT" },
    { "modelProvider": "GLM",      "modelId": "glm-4",         "promptStrategy": "COT_FEW_SHOT" }
  ]
}
```

**Response（202 Accepted）：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "comparisonId": "cmp-uuid",
    "totalVariants": 9,
    "jobIds": ["job-001", "job-002", "..."]
  },
  "traceId": "abc123"
}
```

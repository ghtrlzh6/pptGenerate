# API 通用约定

> 导航：[READ-AI.md](../../READ-AI.md) | [project-outline.md](./project-outline.md) | [content-eval.md](./content-eval.md)

Base Path: `/api/v1`

---

## 统一响应信封

所有接口均返回以下格式：

```json
{
  "code": 0,
  "message": "ok",
  "data": { },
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

---

## 业务错误码

| 错误码 | HTTP 状态 | 含义 |
|--------|-----------|------|
| `40001` | 400 | 参数校验失败 |
| `40401` | 404 | 项目不存在 |
| `40402` | 404 | 大纲未生成（内容补全/评估时前置检查） |
| `40403` | 404 | 文档不存在 |
| `42901` | 429 | LLM API 限流 |
| `50001` | 500 | LLM 调用失败（超时/网络/模型错误） |
| `50002` | 500 | 向量库写入失败 |
| `50003` | 500 | JSON Schema 校验失败（重试耗尽） |

---

## SSE 事件格式（所有流式端点通用）

所有 SSE 端点均推送以下格式的事件：

```
event: PROGRESS
data: {"jobId":"uuid","stage":"GENERATING","progress":60,"message":"正在生成第3章..."}

event: DONE
data: {"jobId":"uuid","stage":"DONE","resultId":"outline-uuid-或-report-uuid"}

event: ERROR
data: {"jobId":"uuid","stage":"ERROR","errorCode":50001,"message":"LLM调用超时"}
```

**`stage` 枚举值：**

| stage | 说明 |
|-------|------|
| `QUEUED` | 任务已入队，等待处理 |
| `GENERATING` | LLM 正在生成 |
| `VALIDATING` | JSON Schema 校验中 |
| `RETRIEVING` | RAG 检索中 |
| `CONDENSING` | LLM 内容浓缩中 |
| `PERSISTING` | 持久化到数据库 |
| `DONE` | 完成 |
| `ERROR` | 失败（含 errorCode） |

> **前端接入方式**：使用 `EventSource` 订阅 SSE 端点，收到 `DONE` 或 `ERROR` 后关闭连接。

---

## 模型管理接口

### 查询已配置模型

```
GET /api/v1/models
```

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": [
    {
      "provider": "DEEPSEEK",
      "modelId": "deepseek-chat",
      "displayName": "DeepSeek Chat",
      "isDefault": true,
      "supportedFeatures": ["OUTLINE", "CONTENT", "JUDGE"]
    },
    {
      "provider": "QWEN",
      "modelId": "qwen-plus",
      "displayName": "通义千问 Plus",
      "isDefault": false,
      "supportedFeatures": ["OUTLINE", "CONTENT", "EMBEDDING"]
    }
  ],
  "traceId": "abc123"
}
```

### 测试 LLM 连通性

```
POST /api/v1/models/test
```

**Request Body：**
```json
{
  "provider": "DEEPSEEK",
  "modelId": "deepseek-chat"
}
```

**Response：**
```json
{
  "code": 0, "message": "ok",
  "data": {
    "provider": "DEEPSEEK",
    "modelId": "deepseek-chat",
    "latencyMs": 342,
    "success": true,
    "sampleResponse": "Hello, I am DeepSeek..."
  },
  "traceId": "abc123"
}
```

### 设为默认模型

```
PUT /api/v1/models/{modelId}/default
```

**Response：** `{"code": 0, "message": "ok", "data": null, "traceId": "abc123"}`

---

## 系统接口

| Path | 说明 |
|------|------|
| `GET /actuator/health` | 健康检查（Spring Boot Actuator） |
| `GET /v3/api-docs` | OpenAPI 3.1 JSON 规范 |
| `GET /swagger-ui.html` | Swagger UI 交互文档 |

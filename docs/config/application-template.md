# application.yml 完整配置模板

> 导航：[READ-AI.md](../READ-AI.md) | [dependencies.md](./dependencies.md)
>
> **用途**：Session 0.2 必读。以下是完整的配置模板，`${...}` 为环境变量占位符，`# [必填]` 标注必须替换的项。

---

## `application.yml`（主配置，提交到 Git）

```yaml
spring:
  application:
    name: ppt-outline-generate

  # ── 数据库 ──────────────────────────────────────────────
  datasource:
    url: jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/ppt_outline_db?useUnicode=true&characterEncoding=utf8mb4&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
    username: ${DB_USER:root}
    password: ${DB_PASSWORD:root}
    driver-class-name: com.mysql.cj.jdbc.Driver
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000

  # ── Flyway ──────────────────────────────────────────────
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
    validate-on-migrate: true

  # ── Redis ───────────────────────────────────────────────
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      database: 0
      timeout: 3000ms
      lettuce:
        pool:
          max-active: 16
          max-idle: 8
          min-idle: 2

  # ── 文件上传大小限制 ─────────────────────────────────────
  servlet:
    multipart:
      max-file-size: 50MB
      max-request-size: 55MB

  # ── Jackson ─────────────────────────────────────────────
  jackson:
    default-property-inclusion: non_null
    time-zone: Asia/Shanghai
    date-format: yyyy-MM-dd'T'HH:mm:ss'Z'

# ── LangChain4j ──────────────────────────────────────────
# 注意：DeepSeek 和 GLM 均通过 OpenAI 兼容协议接入，使用 open-ai adapter
langchain4j:
  open-ai:
    # DeepSeek 配置（主模型）
    chat-model:
      api-key: ${DEEPSEEK_API_KEY:}        # [必填] DeepSeek API Key
      base-url: https://api.deepseek.com/v1
      model-name: deepseek-chat
      temperature: 0.7
      max-tokens: 4096
      timeout: 60s
      log-requests: true
      log-responses: false

  # 通义千问（Qwen）配置 — dashscope adapter
  # 注意：dashscope 的 bean 名称与 open-ai 不同
  dashscope:
    chat-model:
      api-key: ${QWEN_API_KEY:}             # [必填] 阿里云 DashScope API Key
      model-name: qwen-plus
      temperature: 0.7
      max-tokens: 4096
      timeout: 60s

    # Embedding 模型（用于 RAG 向量化）
    embedding-model:
      api-key: ${QWEN_API_KEY:}
      model-name: text-embedding-v3

# ── Milvus ────────────────────────────────────────────────
milvus:
  host: ${MILVUS_HOST:localhost}
  port: ${MILVUS_PORT:19530}
  database: default
  # 集合名称
  global-collection: ppt_global_knowledge
  # 向量维度（text-embedding-v3 输出 1536 维）
  vector-dimension: 1536
  # HNSW 索引参数
  index:
    type: HNSW
    metric-type: COSINE
    m: 16
    ef-construction: 200

# ── MyBatis-Plus ──────────────────────────────────────────
mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 开发环境打印SQL，生产删除
    default-enum-type-handler: org.apache.ibatis.type.EnumNameTypeHandler
  global-config:
    db-config:
      logic-delete-field: deletedAt        # 软删除字段（驼峰）
      logic-delete-value: "now(3)"         # 删除时写入当前时间
      logic-not-delete-value: "null"       # 未删除时为 null
  mapper-locations: classpath*:mapper/**/*.xml
  type-handlers-package: com.ppt.infrastructure.persistence.handler

# ── SpringDoc OpenAPI ─────────────────────────────────────
springdoc:
  api-docs:
    path: /v3/api-docs
  swagger-ui:
    path: /swagger-ui.html
    operations-sorter: method
  packages-to-scan: com.ppt.api

# ── Actuator ─────────────────────────────────────────────
management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus,metrics
  endpoint:
    health:
      show-details: always
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      application: ${spring.application.name}

# ── 应用自定义配置 ─────────────────────────────────────────
app:
  # LLM 限流（每分钟每 provider 最大请求数）
  llm:
    rate-limit:
      deepseek: 60
      qwen: 30
      glm: 30
    # GLM 配置（复用 OpenAI adapter，单独配置 base-url）
    glm:
      api-key: ${GLM_API_KEY:}              # [必填] 智谱 AI API Key
      base-url: https://open.bigmodel.cn/api/paas/v4/
      model-name: glm-4

  # 网络搜索
  search:
    serpapi:
      api-key: ${SERPAPI_KEY:}
      enabled: false                         # 默认关闭，按需开启
    bing:
      api-key: ${BING_SEARCH_KEY:}
      enabled: false

  # 大纲生成
  outline:
    # 触发两阶段生成的页面数阈值
    staged-generation-threshold: 12
    # 触发 Map-Reduce 的文档字符数阈值
    map-reduce-char-threshold: 8000

  # Skill 长期记忆
  skill:
    # 触发 Skill 提炼的最低评估分
    extraction-score-threshold: 85.0
    # 检索注入的 Skill 数量
    top-k: 2
```

---

## `application-local.yml`（本地开发覆盖，不提交 Git）

```yaml
# 本地开发环境覆盖配置
spring:
  datasource:
    username: root
    password: your_local_password   # [必填] 替换为本地 MySQL 密码

mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl  # 本地打印 SQL

logging:
  level:
    com.ppt: DEBUG
    dev.langchain4j: DEBUG           # 查看 LLM 请求/响应
    org.springframework.web: INFO

app:
  llm:
    glm:
      api-key: "your-glm-api-key"    # [必填]
  search:
    serpapi:
      api-key: "your-serpapi-key"

langchain4j:
  open-ai:
    chat-model:
      api-key: "your-deepseek-api-key"  # [必填]
      log-requests: true
      log-responses: true              # 本地环境打印完整响应
  dashscope:
    chat-model:
      api-key: "your-qwen-api-key"     # [必填]
    embedding-model:
      api-key: "your-qwen-api-key"     # [必填]
```

---

## `docker-compose.yml`

```yaml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: ppt_mysql
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: ppt_outline_db
      MYSQL_CHARACTER_SET_SERVER: utf8mb4
      MYSQL_COLLATION_SERVER: utf8mb4_unicode_ci
    ports:
      - "3306:3306"
    volumes:
      - ppt_mysql_data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost", "-uroot", "-proot"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: ppt_redis
    ports:
      - "6379:6379"
    command: redis-server --appendonly yes
    volumes:
      - ppt_redis_data:/data

  # Milvus 单机版（Standalone）
  etcd:
    image: quay.io/coreos/etcd:v3.5.5
    container_name: ppt_milvus_etcd
    environment:
      - ETCD_AUTO_COMPACTION_MODE=revision
      - ETCD_AUTO_COMPACTION_RETENTION=1000
      - ETCD_QUOTA_BACKEND_BYTES=4294967296
      - ETCD_SNAPSHOT_COUNT=50000
    command: etcd -advertise-client-urls=http://127.0.0.1:2379 -listen-client-urls http://0.0.0.0:2379 --data-dir /etcd
    volumes:
      - ppt_etcd_data:/etcd

  minio:
    image: minio/minio:RELEASE.2023-03-13T19-46-17Z
    container_name: ppt_milvus_minio
    environment:
      MINIO_ACCESS_KEY: minioadmin
      MINIO_SECRET_KEY: minioadmin
    ports:
      - "9001:9001"
      - "9000:9000"
    command: minio server /minio_data --console-address ":9001"
    volumes:
      - ppt_minio_data:/minio_data
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:9000/minio/health/live"]
      interval: 30s
      timeout: 20s
      retries: 3

  milvus:
    image: milvusdb/milvus:v2.4.4
    container_name: ppt_milvus
    command: ["milvus", "run", "standalone"]
    environment:
      ETCD_ENDPOINTS: etcd:2379
      MINIO_ADDRESS: minio:9000
    ports:
      - "19530:19530"
      - "9091:9091"
    depends_on:
      - etcd
      - minio
    volumes:
      - ppt_milvus_data:/var/lib/milvus

volumes:
  ppt_mysql_data:
  ppt_redis_data:
  ppt_etcd_data:
  ppt_minio_data:
  ppt_milvus_data:
```

---

## 环境变量速查表

| 变量名 | 必填 | 示例值 | 说明 |
|--------|------|--------|------|
| `DEEPSEEK_API_KEY` | ✅ | `sk-xxx` | DeepSeek API Key |
| `QWEN_API_KEY` | ✅ | `sk-xxx` | 阿里云 DashScope Key（Qwen + Embedding） |
| `GLM_API_KEY` | ✅ | `xxx.xxx` | 智谱 AI API Key |
| `DB_HOST` | 否 | `localhost` | MySQL 主机 |
| `DB_PASSWORD` | ✅（生产） | - | MySQL 密码 |
| `REDIS_HOST` | 否 | `localhost` | Redis 主机 |
| `SERPAPI_KEY` | 否 | `xxx` | SerpAPI Key（网络搜索，可选） |
| `BING_SEARCH_KEY` | 否 | `xxx` | Bing Search API Key（可选） |
| `MILVUS_HOST` | 否 | `localhost` | Milvus 主机 |

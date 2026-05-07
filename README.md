# PPT Outline Generate

AI 驱动的 PPT 大纲生成系统。输入主题或文档，自动调用大语言模型生成结构化 PPT 大纲，并支持一键导出 PPTX 文件。

## 技术栈

- **后端**：Java 17 + Spring Boot 3.2.5，六边形架构（Ports & Adapters）
- **ORM**：MyBatis-Plus 3.5.5 + Flyway 数据库迁移
- **LLM 接入**：LangChain4j 0.35.0，支持 DeepSeek / Qwen / GLM
- **PPTX 生成**：Apache POI 5.2.5
- **前端**：Vue 3.4 + Vite 5.2 + Element Plus 2.7
- **基础设施**：MySQL 8.0 / Redis 7 / Milvus 2.4（向量数据库）

---

## 环境要求

| 工具 | 版本要求 |
|------|----------|
| JDK | 17 或以上 |
| Maven | 3.8 或以上 |
| Node.js | 18 或以上 |
| Docker & Docker Compose | 任意近期版本 |

---

## 方式一：本地开发模式（推荐调试用）

### 第一步：启动基础设施（MySQL + Redis）

```bash
docker-compose up -d mysql redis
```

> 如需 RAG 向量检索功能，还需启动 Milvus：
> ```bash
> docker-compose up -d etcd minio milvus
> ```

### 第二步：配置 API Key

编辑 `ppt-bootstrap/src/main/resources/application-local.yml`，填入真实的 LLM API Key：

```yaml
langchain4j:
  open-ai:
    chat-model:
      api-key: "sk-你的DeepSeek-API-Key"   # DeepSeek，默认使用
  dashscope:
    chat-model:
      api-key: "your-qwen-api-key"           # 通义千问（可选）
    embedding-model:
      api-key: "your-qwen-api-key"

app:
  llm:
    glm:
      api-key: "your-glm-api-key"            # 智谱 GLM（可选）
```

> DeepSeek API 申请地址：https://platform.deepseek.com/

### 第三步：启动后端

```bash
# 编译并打包（跳过测试）
mvn package -DskipTests -pl ppt-bootstrap -am

# 以 local profile 启动
java -jar ppt-bootstrap/target/ppt-bootstrap-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

后端启动后监听 `http://localhost:8080`，验证：

```bash
curl http://localhost:8080/actuator/health
# 返回 {"status":"UP",...} 即为成功
```

API 文档（Swagger UI）：`http://localhost:8080/swagger-ui.html`

### 第四步：启动前端

```bash
cd ppt-frontend

# 首次运行需安装依赖（推荐使用国内镜像）
npm install --registry https://registry.npmmirror.com

# 启动开发服务器
npm run dev
```

前端启动后访问 `http://localhost:5173`，API 请求自动代理到后端 8080 端口。

---

## 方式二：Docker Compose 一键部署

### 第一步：配置环境变量

在项目根目录创建 `.env` 文件：

```env
DEEPSEEK_API_KEY=sk-你的DeepSeek-API-Key
QWEN_API_KEY=your-qwen-api-key
GLM_API_KEY=your-glm-api-key
```

### 第二步：构建并启动所有服务

```bash
# 构建镜像并启动（首次需要较长时间）
docker-compose up -d --build
```

### 第三步：访问应用

| 服务 | 地址 |
|------|------|
| 前端页面 | http://localhost |
| 后端 API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| 健康检查 | http://localhost:8080/actuator/health |

---

## 项目结构

```
pptOutlineGenerate/
├── ppt-common/          # 通用工具、枚举、异常
├── ppt-domain/          # 领域模型、端口接口（业务核心）
├── ppt-application/     # 应用服务（用例编排）
├── ppt-api/             # HTTP 控制器、DTO
├── ppt-infrastructure/  # 基础设施适配器
│   ├── llm-adapter/         # LLM 调用（DeepSeek/Qwen/GLM）
│   ├── persistence-adapter/ # MySQL 持久化（MyBatis-Plus）
│   ├── cache-adapter/       # Redis 缓存
│   ├── rag-adapter/         # Milvus 向量检索
│   ├── search-adapter/      # 网络搜索
│   └── ppt-generator-adapter/ # PPTX 文件生成（Apache POI）
├── ppt-bootstrap/       # Spring Boot 启动模块、配置文件
├── ppt-frontend/        # Vue 3 前端 SPA
└── docker-compose.yml   # 完整编排配置
```

## Docker Compose 服务说明

| 服务名 | 端口 | 说明 |
|--------|------|------|
| `mysql` | 33306 | MySQL 8.0，数据库名 `ppt_outline_db` |
| `redis` | 6379 | Redis 7，持久化开启 |
| `etcd` | - | Milvus 元数据存储 |
| `minio` | 9000/9001 | Milvus 对象存储 |
| `milvus` | 19530 | 向量数据库 |
| `backend` | 8080 | Spring Boot 后端 |
| `frontend` | 80 | Nginx 静态文件 + API 反代 |

---

## 常见问题

**Q：npm install 超时或失败**

网络问题时加上国内镜像和超时参数：
```bash
npm install --registry https://registry.npmmirror.com --network-timeout 300000
```

**Q：后端启动报 `Communications link failure`**

MySQL 未就绪，等待 docker-compose healthcheck 通过后再启动后端。local profile 连接端口为 `33306`，非默认 3306。

**Q：LLM 调用返回空或报错**

检查 `application-local.yml` 中对应模型的 `api-key` 是否已填写，以及网络是否可访问 DeepSeek/Qwen API。

**Q：`FreeMarker template location not found` 警告**

无影响，可忽略（FreeMarker 为可选依赖，未配置模板目录）。

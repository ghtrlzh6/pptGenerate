# Maven 依赖声明

> 导航：[READ-AI.md](../READ-AI.md) | **dependencies.md** | [application-template.yml](./application-template.yml)
>
> **用途**：AI 在 Session 0.1 创建 pom.xml 时必读，避免猜错 artifactId 或版本导致编译失败。

---

## 父 POM — 版本管理（`<dependencyManagement>`）

```xml
<!-- Spring Boot BOM — 管理 Spring 全家桶版本 -->
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.2.5</version>
</parent>

<!-- 以下在 <properties> 中统一声明 -->
<properties>
    <java.version>17</java.version>
    <langchain4j.version>0.35.0</langchain4j.version>
    <mybatis-plus.version>3.5.7</mybatis-plus.version>
    <milvus.version>2.4.4</milvus.version>
    <flyway.version>10.12.0</flyway.version>
    <springdoc.version>2.5.0</springdoc.version>
    <testcontainers.version>1.19.8</testcontainers.version>
</properties>
```

---

## 核心依赖清单

### Spring Boot Starters

```xml
<!-- Web + Validation -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>

<!-- Actuator（健康检查 + Prometheus）-->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>

<!-- Redis -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>

<!-- AOP（用于限流、日志切面）-->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-aop</artifactId>
</dependency>
```

### LangChain4j（AI 集成核心）

```xml
<!-- LangChain4j BOM — 统一管理所有 lc4j 子模块版本 -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-bom</artifactId>
    <version>${langchain4j.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>

<!-- 核心模块（AiServices、ChatMemory、DocumentSplitter 等）-->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j</artifactId>
</dependency>

<!-- Spring Boot 自动配置（@RegisterAiService 等）-->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-spring-boot-starter</artifactId>
</dependency>

<!-- DeepSeek（兼容 OpenAI 协议，使用 openai adapter）-->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai-spring-boot-starter</artifactId>
</dependency>

<!-- 通义千问 Qwen -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-community-dashscope-spring-boot-starter</artifactId>
    <version>${langchain4j.version}</version>
</dependency>

<!-- GLM（智谱 AI，兼容 OpenAI 协议，使用 openai adapter 配置不同 baseUrl）-->
<!-- GLM 使用 langchain4j-open-ai adapter，配置 baseUrl = https://open.bigmodel.cn/api/paas/v4/ -->

<!-- Embedding（文本向量化，Qwen text-embedding-v3 也用 dashscope adapter）-->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-embeddings</artifactId>
</dependency>

<!-- Milvus 向量库集成 -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-milvus</artifactId>
</dependency>
```

### 数据库 & ORM

```xml
<!-- MyBatis-Plus -->
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
    <version>${mybatis-plus.version}</version>
</dependency>

<!-- MySQL Driver -->
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>

<!-- Flyway MySQL -->
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-mysql</artifactId>
</dependency>
```

### Milvus SDK（直接操作，非通过 LangChain4j）

```xml
<!-- 当需要直接操作 Milvus（创建集合、管理索引）时使用 -->
<dependency>
    <groupId>io.milvus</groupId>
    <artifactId>milvus-sdk-java</artifactId>
    <version>${milvus.version}</version>
</dependency>
```

### API 文档

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>${springdoc.version}</version>
</dependency>
```

### 监控

```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

### 工具库

```xml
<!-- PDF 文本提取 -->
<dependency>
    <groupId>org.apache.pdfbox</groupId>
    <artifactId>pdfbox</artifactId>
    <version>3.0.2</version>
</dependency>

<!-- JSON Schema 校验 -->
<dependency>
    <groupId>com.networknt</groupId>
    <artifactId>json-schema-validator</artifactId>
    <version>1.4.0</version>
</dependency>

<!-- FreeMarker 模板引擎 -->
<dependency>
    <groupId>org.freemarker</groupId>
    <artifactId>freemarker</artifactId>
    <version>2.3.33</version>
</dependency>

<!-- Lombok -->
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <optional>true</optional>
</dependency>

<!-- Jackson（Spring Boot 默认已包含，JSON 字段映射用）-->
<dependency>
    <groupId>com.fasterxml.jackson.core</groupId>
    <artifactId>jackson-databind</artifactId>
</dependency>
```

### 测试

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- Testcontainers BOM -->
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers-bom</artifactId>
    <version>${testcontainers.version}</version>
    <type>pom</type>
    <scope>import</scope>
</dependency>

<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>mysql</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>
```

---

## 模块依赖分配原则

| 依赖 | 归属模块 |
|------|---------|
| `langchain4j-spring-boot-starter` | `ppt-bootstrap` |
| `langchain4j-open-ai-spring-boot-starter` | `ppt-infrastructure/llm-adapter` |
| `langchain4j-community-dashscope-spring-boot-starter` | `ppt-infrastructure/llm-adapter` |
| `langchain4j-milvus` | `ppt-infrastructure/rag-adapter` |
| `mybatis-plus-spring-boot3-starter` | `ppt-infrastructure/persistence-adapter` |
| `flyway-mysql` | `ppt-bootstrap` |
| `springdoc-openapi-starter-webmvc-ui` | `ppt-api` |
| `json-schema-validator` | `ppt-domain` |
| `freemarker` | `ppt-domain` |
| `pdfbox` | `ppt-infrastructure/rag-adapter` |
| `micrometer-registry-prometheus` | `ppt-bootstrap` |

---

## 重要版本注意事项

> [!WARNING]
> - `mybatis-plus-spring-boot3-starter` 是 Spring Boot **3.x** 专用包，不要用 `mybatis-plus-boot-starter`（那是 2.x 用的）
> - LangChain4j Qwen 适配在 `langchain4j-community` 子包下，不在主包内
> - GLM **不需要**专用 adapter，使用 OpenAI adapter 配置 `base-url: https://open.bigmodel.cn/api/paas/v4/` 即可
> - DeepSeek 同上，使用 OpenAI adapter 配置 `base-url: https://api.deepseek.com/v1`

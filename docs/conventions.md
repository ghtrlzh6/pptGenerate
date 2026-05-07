# 编码约定

> 导航：[READ-AI.md](../READ-AI.md) | **conventions.md**
>
> **用途**：每个 Session 开始前必读，保证跨 Session 代码风格一致。包含包结构、异常处理、关键框架用法约定。

---

## 1. 包结构约定

```
com.ppt/
├── common/                          # ppt-common 模块
│   ├── enums/                       # SourceType, PromptStrategy, ModelProvider, ProjectStatus...
│   ├── exception/                   # BusinessException, ErrorCode
│   ├── dto/                         # 跨模块共享的 DTO（不含 API 层 DTO）
│   └── util/                        # 工具类

├── domain/                          # ppt-domain 模块
│   ├── outline/
│   │   ├── model/                   # OutlineProject, OutlineChapter, OutlinePage（聚合根/实体）
│   │   ├── port/                    # 端口接口（OutlineProjectRepository, LlmPort...）
│   │   └── service/                 # OutlineGenerationDomainService
│   ├── content/
│   │   ├── model/                   # PageContent, RetrievedChunk, EnrichedContent
│   │   ├── port/                    # RetrievalPort, ContentCondensationPort
│   │   └── service/                 # ContentCondensationService, QueryRewritingService
│   └── evaluation/
│       ├── model/                   # EvaluationReport, ScoreResult
│       ├── port/                    # EvaluationPort
│       └── scorer/                  # StructuralRationalityScorer, InfoDensityScorer...

├── application/                     # ppt-application 模块
│   ├── outline/                     # OutlineApplicationService
│   ├── content/                     # ContentEnrichApplicationService
│   ├── evaluation/                  # EvaluationApplicationService
│   └── job/                         # AsyncJobService, SseEmitterRegistry

├── api/                             # ppt-api 模块
│   ├── controller/                  # ProjectController, OutlineController, ContentController...
│   ├── dto/request/                 # CreateProjectRequest, GenerateOutlineRequest...
│   ├── dto/response/                # ApiResponse<T>, ProjectDetailResponse...
│   └── config/                      # SpringDocConfig, GlobalExceptionHandler

└── infrastructure/                  # ppt-infrastructure 模块（子模块）
    ├── llm/                         # llm-adapter
    │   ├── adapter/                 # LangChain4jLlmAdapter（实现 LlmPort）
    │   └── config/                  # LangChain4jConfig
    ├── rag/                         # rag-adapter
    │   ├── adapter/                 # MilvusRetrievalAdapter, DocumentIndexingService
    │   └── config/                  # MilvusConfig
    ├── search/                      # search-adapter
    │   └── adapter/                 # SerpApiAdapter, BingSearchAdapter
    ├── persistence/                 # persistence-adapter
    │   ├── mapper/                  # PptProjectMapper, PptChapterMapper...
    │   ├── entity/                  # PptProjectDO, PptChapterDO...（DO = Data Object）
    │   ├── handler/                 # JsonTypeHandler, ListTypeHandler（JSON 字段处理）
    │   └── repository/             # OutlineProjectRepositoryImpl（实现领域端口）
    └── cache/                       # cache-adapter
        └── service/                 # OutlineCacheService, PromptTemplateCache...
```

---

## 2. 异常处理约定

### 错误码定义（`ErrorCode.java`）

```java
public enum ErrorCode {
    // 参数类
    PARAM_INVALID(40001, "参数校验失败"),
    // 资源不存在类
    PROJECT_NOT_FOUND(40401, "项目不存在"),
    OUTLINE_NOT_GENERATED(40402, "大纲尚未生成"),
    DOCUMENT_NOT_FOUND(40403, "文档不存在"),
    // 限流类
    LLM_RATE_LIMITED(42901, "LLM API 调用频率超限"),
    // 服务端类
    LLM_CALL_FAILED(50001, "LLM 调用失败"),
    VECTOR_STORE_ERROR(50002, "向量库操作失败"),
    LLM_OUTPUT_INVALID(50003, "LLM 输出 JSON Schema 校验失败（重试耗尽）");

    private final int code;
    private final String defaultMessage;
}
```

### 业务异常（`BusinessException.java`）

```java
@Getter
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;
    private final String message;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.message = message;
    }
}
```

### 全局异常处理器（`GlobalExceptionHandler.java`）

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 业务异常 → 对应 HTTP 状态码
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex) {
        int httpStatus = resolveHttpStatus(ex.getErrorCode());
        return ResponseEntity.status(httpStatus)
            .body(ApiResponse.error(ex.getErrorCode().getCode(), ex.getMessage()));
    }

    // 参数校验失败
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest()
            .body(ApiResponse.error(40001, message));
    }

    private int resolveHttpStatus(ErrorCode code) {
        return switch (code) {
            case PARAM_INVALID -> 400;
            case PROJECT_NOT_FOUND, OUTLINE_NOT_GENERATED, DOCUMENT_NOT_FOUND -> 404;
            case LLM_RATE_LIMITED -> 429;
            default -> 500;
        };
    }
}
```

### ApiResponse 包装（`ApiResponse.java`）

```java
@Data
@Builder
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;
    private String traceId;

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
            .code(0).message("ok").data(data)
            .traceId(MDC.get("traceId"))
            .build();
    }

    public static ApiResponse<Void> error(int code, String message) {
        return ApiResponse.<Void>builder()
            .code(code).message(message)
            .traceId(MDC.get("traceId"))
            .build();
    }
}
```

---

## 3. LangChain4j AiServices 用法约定

> 这是项目中 LLM 结构化输出的**唯一**方式，不要直接调用 `ChatLanguageModel.generate()`。

### 接口定义模式

```java
// 在 ppt-infrastructure/llm-adapter 中定义
public interface OutlineAiService {

    // 方式一：直接返回 POJO（LangChain4j 自动解析 JSON）
    @SystemMessage("{{systemPrompt}}")
    @UserMessage("{{userPrompt}}")
    GeneratedOutline generateOutline(
        @V("systemPrompt") String systemPrompt,
        @V("userPrompt") String userPrompt
    );

    // 方式二：返回 String（需手动解析，用于需要后处理的场景）
    @SystemMessage("{{systemPrompt}}")
    @UserMessage("{{userPrompt}}")
    String generateRaw(
        @V("systemPrompt") String systemPrompt,
        @V("userPrompt") String userPrompt
    );
}
```

### 注册 Bean

```java
@Configuration
public class LangChain4jConfig {

    @Bean
    public OutlineAiService outlineAiService(ChatLanguageModel deepSeekModel) {
        return AiServices.builder(OutlineAiService.class)
            .chatLanguageModel(deepSeekModel)
            .build();
    }

    // 多模型场景：在 Adapter 中根据 ModelProvider 枚举动态选择
    @Bean
    @Qualifier("deepseek")
    public ChatLanguageModel deepSeekModel(
            @Value("${langchain4j.open-ai.chat-model.api-key}") String apiKey) {
        return OpenAiChatModel.builder()
            .apiKey(apiKey)
            .baseUrl("https://api.deepseek.com/v1")
            .modelName("deepseek-chat")
            .temperature(0.7)
            .build();
    }

    @Bean
    @Qualifier("glm")
    public ChatLanguageModel glmModel(
            @Value("${app.llm.glm.api-key}") String apiKey) {
        return OpenAiChatModel.builder()
            .apiKey(apiKey)
            .baseUrl("https://open.bigmodel.cn/api/paas/v4/")
            .modelName("glm-4")
            .temperature(0.7)
            .build();
    }
}
```

### GeneratedOutline POJO（结构化输出目标）

```java
// 字段名必须与 LLM 输出的 JSON key 完全一致（或用 @JsonProperty 映射）
@Data
public class GeneratedOutline {
    private List<GeneratedChapter> chapters;

    @Data
    public static class GeneratedChapter {
        private Integer order;
        private String title;
        private String speakerNotes;
        private List<GeneratedPage> pages;
    }

    @Data
    public static class GeneratedPage {
        private Integer order;
        private String headline;
        private List<String> keyPoints;
    }
}
```

---

## 4. MyBatis-Plus 约定

### DO 命名与注解

```java
@Data
@TableName("ppt_page")
public class PptPageDO {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String pageId;          // UUID 业务主键
    private String chapterId;
    private String projectId;
    private Integer pageOrder;
    private String headline;

    // JSON 字段：使用自定义 TypeHandler
    @TableField(typeHandler = JsonListTypeHandler.class)
    private List<String> keyPoints;

    private String contentStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
```

### JSON 字段 TypeHandler

```java
// 放在 com.ppt.infrastructure.persistence.handler 包
@MappedTypes(List.class)
@MappedJdbcTypes(JdbcType.VARCHAR)
public class JsonListTypeHandler extends BaseTypeHandler<List<String>> {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i,
                                     List<String> parameter, JdbcType jdbcType) throws SQLException {
        try {
            ps.setString(i, MAPPER.writeValueAsString(parameter));
        } catch (JsonProcessingException e) {
            throw new SQLException("Failed to serialize List to JSON", e);
        }
    }

    @Override
    public List<String> getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return deserialize(rs.getString(columnName));
    }

    // ... 其他 getNullableResult 重载

    private List<String> deserialize(String json) throws SQLException {
        if (json == null) return null;
        try {
            return MAPPER.readValue(json, new TypeReference<List<String>>() {});
        } catch (JsonProcessingException e) {
            throw new SQLException("Failed to deserialize JSON to List", e);
        }
    }
}
```

### 软删除配置

MyBatis-Plus 全局软删除已在 `application.yml` 配置，DO 中只需声明字段：

```java
// 软删除字段（在 application.yml 中已配置 logic-delete-field: deletedAt）
private LocalDateTime deletedAt;  // null=未删除，非null=已删除时间
```

---

## 5. SSE 推流约定（Spring MVC）

```java
// SseEmitterRegistry — 管理 jobId → SseEmitter 映射
@Component
public class SseEmitterRegistry {
    // 超时设为 5 分钟（大于最长任务时间）
    private static final long SSE_TIMEOUT_MS = 5 * 60 * 1000L;
    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public SseEmitter create(String jobId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emitters.put(jobId, emitter);
        emitter.onCompletion(() -> emitters.remove(jobId));
        emitter.onTimeout(() -> emitters.remove(jobId));
        return emitter;
    }

    public void sendProgress(String jobId, int progress, String message, String stage) {
        SseEmitter emitter = emitters.get(jobId);
        if (emitter == null) return;
        try {
            Map<String, Object> data = Map.of(
                "jobId", jobId, "stage", stage,
                "progress", progress, "message", message
            );
            emitter.send(SseEmitter.event()
                .name("PROGRESS")
                .data(data, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            emitters.remove(jobId);
        }
    }

    public void sendDone(String jobId, String resultId) {
        SseEmitter emitter = emitters.get(jobId);
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event()
                .name("DONE")
                .data(Map.of("jobId", jobId, "stage", "DONE", "resultId", resultId),
                      MediaType.APPLICATION_JSON));
            emitter.complete();
        } catch (IOException e) {
            emitters.remove(jobId);
        }
    }
}

// Controller 中的 SSE 端点（返回 SseEmitter，不能加 @ResponseBody）
@GetMapping(value = "/projects/{projectId}/outlines/generate/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public SseEmitter streamOutlineGeneration(@PathVariable String projectId,
                                           @RequestParam String jobId) {
    return sseEmitterRegistry.create(jobId);
}
```

---

## 6. 虚拟线程（异步任务）约定

Spring Boot 3.2 + Java 21 已默认支持虚拟线程，在 `application.yml` 中启用：

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

使用 `@Async` 注解触发异步任务，无需手动管理线程池：

```java
@Service
public class OutlineApplicationService {

    @Async  // 交给虚拟线程执行
    public void executeGenerationAsync(String jobId, GenerationContext ctx) {
        try {
            // 1. 更新 async_job status = RUNNING
            // 2. 执行生成逻辑
            // 3. SSE 推送进度
            // 4. 完成后 status = COMPLETED，SSE 推送 DONE
        } catch (Exception e) {
            // status = FAILED，SSE 推送 ERROR
        }
    }
}
```

---

## 7. 领域层与基础设施层的分离约定

- **领域层（ppt-domain）不得依赖** Spring、MyBatis、LangChain4j 等框架类
- 领域层通过**端口接口**（Port）定义对外能力，基础设施层提供实现
- 领域对象（聚合根/实体）使用纯 Java POJO，不加 `@Entity`、`@TableName` 等框架注解
- 数据转换（DO ↔ 领域对象）在 `RepositoryImpl` 中完成，领域层不可见 DO

```
LlmPort（domain/port/）← interface
    ↑ implements
LangChain4jLlmAdapter（infrastructure/llm/adapter/）← 实现类，可依赖 LangChain4j
```

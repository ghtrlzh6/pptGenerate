package com.ppt.domain.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.GeneratedOutline;
import com.ppt.domain.model.PromptTemplate;
import com.ppt.domain.port.LlmOutputValidatorPort;
import com.ppt.domain.port.LlmPort;
import com.ppt.domain.port.PromptTemplatePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 领域服务：大纲生成。
 *
 * <p>流程（来自 docs/architecture.md §6 流程A）：
 * <ol>
 *   <li>通过 {@link PromptTemplatePort} 加载 Prompt 模板</li>
 *   <li>通过 {@link PromptRenderService} 渲染 System/User Prompt</li>
 *   <li>通过 {@link LlmPort} 调用 LLM 获取原始输出</li>
 *   <li>通过 {@link LlmOutputValidatorPort} 校验 JSON Schema</li>
 *   <li>校验失败时委托 {@link LlmRetryService} 进行最多2次重试</li>
 *   <li>成功后反序列化为 {@link GeneratedOutline}</li>
 * </ol>
 *
 * <p>不依赖 Spring，可在单元测试中直接实例化。
 */
public class OutlineGenerationDomainService {

    private static final Logger log = LoggerFactory.getLogger(OutlineGenerationDomainService.class);

    private static final String GEN_TYPE = "OUTLINE";
    private static final String LANGUAGE  = "ZH";

    private final PromptTemplatePort promptTemplatePort;
    private final PromptRenderService promptRenderService;
    private final LlmPort llmPort;
    private final LlmOutputValidatorPort validator;
    private final LlmRetryService llmRetryService;
    private final ObjectMapper objectMapper;

    public OutlineGenerationDomainService(PromptTemplatePort promptTemplatePort,
                                          PromptRenderService promptRenderService,
                                          LlmPort llmPort,
                                          LlmOutputValidatorPort validator,
                                          LlmRetryService llmRetryService) {
        this.promptTemplatePort = promptTemplatePort;
        this.promptRenderService = promptRenderService;
        this.llmPort = llmPort;
        this.validator = validator;
        this.llmRetryService = llmRetryService;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 生成 PPT 大纲。
     *
     * @param projectId      项目 ID（用于日志追踪）
     * @param sourceText     用户输入主题或文档内容
     * @param targetAudience 目标受众描述
     * @param targetPageCount 期望页数
     * @param strategy       Prompt 策略（COT / FEW_SHOT / COT_FEW_SHOT）
     * @param modelProvider  LLM 提供商
     * @param modelId        模型版本
     * @param temperature    采样温度
     * @param topP           top-p 参数
     * @return 校验通过、反序列化后的大纲对象
     */
    public GeneratedOutline generateOutline(String projectId,
                                            String sourceText,
                                            String targetAudience,
                                            int targetPageCount,
                                            PromptStrategy strategy,
                                            ModelProvider modelProvider,
                                            String modelId,
                                            double temperature,
                                            double topP) {
        log.info("[OutlineGeneration] start, projectId={}, strategy={}, provider={}",
                projectId, strategy, modelProvider);

        // 1. 加载 Prompt 模板
        PromptTemplate template = promptTemplatePort
                .findActiveTemplate(GEN_TYPE, strategy.name(), LANGUAGE)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR,
                        "未找到激活的 Prompt 模板：genType=" + GEN_TYPE
                        + ", strategy=" + strategy + ", lang=" + LANGUAGE));

        // 2. 渲染 System/User Prompt
        Map<String, Object> variables = Map.of(
                "sourceText",     sourceText,
                "targetAudience", targetAudience,
                "targetPageCount", targetPageCount
        );
        PromptRenderService.RenderedPrompt rendered = promptRenderService.renderBoth(template, variables);
        String systemPrompt = rendered.getSystemPrompt();
        String userPrompt   = rendered.getUserPrompt();

        // 3. 调用 LLM
        String rawResponse = llmPort.generateOutlineRaw(
                systemPrompt, userPrompt, modelProvider, modelId, temperature, topP);
        log.debug("[OutlineGeneration] LLM raw response length={}", rawResponse == null ? 0 : rawResponse.length());

        // 4. 校验 JSON Schema
        LlmOutputValidatorPort.ValidationResult result = validator.validate(rawResponse);
        if (!result.isValid()) {
            log.warn("[OutlineGeneration] initial validation failed: {}", result.getErrorMessage());
            // 5. 委托 LlmRetryService 重试（最多2次）
            rawResponse = llmRetryService.retryWithCorrection(
                    systemPrompt, userPrompt, modelProvider, modelId,
                    temperature, topP, rawResponse);
        }

        // 6. 反序列化为 GeneratedOutline
        GeneratedOutline outline = deserialize(rawResponse);
        log.info("[OutlineGeneration] done, projectId={}, chapters={}, totalPages={}",
                projectId, outline.chapterCount(), outline.totalPageCount());
        return outline;
    }

    // ----------------------------------------------------------------
    // 内部：将 LLM 输出的 JSON 反序列化为 GeneratedOutline
    // ----------------------------------------------------------------
    private GeneratedOutline deserialize(String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            GeneratedOutline outline = new GeneratedOutline();

            JsonNode chaptersNode = root.get("chapters");
            if (chaptersNode == null || !chaptersNode.isArray()) {
                throw new BusinessException(ErrorCode.LLM_OUTPUT_INVALID,
                        "LLM 输出缺少 chapters 字段");
            }

            List<GeneratedOutline.GeneratedChapter> chapters = new ArrayList<>();
            for (JsonNode chNode : chaptersNode) {
                GeneratedOutline.GeneratedChapter chapter = new GeneratedOutline.GeneratedChapter();
                chapter.setChapterOrder(chNode.path("order").asInt());
                chapter.setTitle(chNode.path("title").asText());
                chapter.setSpeakerNotes(chNode.path("speakerNotes").asText(null));

                List<GeneratedOutline.GeneratedPage> pages = new ArrayList<>();
                JsonNode pagesNode = chNode.get("pages");
                if (pagesNode != null && pagesNode.isArray()) {
                    for (JsonNode pgNode : pagesNode) {
                        GeneratedOutline.GeneratedPage page = new GeneratedOutline.GeneratedPage();
                        page.setPageOrder(pgNode.path("order").asInt());
                        page.setHeadline(pgNode.path("headline").asText());
                        page.setSpeakerNotes(pgNode.path("speakerNotes").asText(null));

                        List<String> keyPoints = objectMapper.convertValue(
                                pgNode.get("keyPoints"),
                                new TypeReference<List<String>>() {});
                        page.setKeyPoints(keyPoints != null ? keyPoints : new ArrayList<>());
                        pages.add(page);
                    }
                }
                chapter.setPages(pages);
                chapters.add(chapter);
            }
            outline.setChapters(chapters);

            // title / targetPageCount (optional fields)
            if (root.has("title")) outline.setTitle(root.get("title").asText());
            if (root.has("targetPageCount")) outline.setTargetPageCount(root.get("targetPageCount").asInt());

            return outline;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.LLM_OUTPUT_INVALID,
                    "LLM 输出 JSON 反序列化失败：" + e.getMessage());
        }
    }
}

package com.ppt.domain.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ppt.common.enums.ModelProvider;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.EnrichedContent;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.PromptTemplate;
import com.ppt.domain.model.RetrievedChunk;
import com.ppt.domain.port.ContentCondensationPort;
import com.ppt.domain.port.LlmPort;
import com.ppt.domain.port.PromptTemplatePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 领域服务：内容浓缩。
 *
 * <p>流程：
 * <ol>
 *   <li>从 DB/缓存加载 CONDENSATION 模板</li>
 *   <li>用 FreeMarker 渲染 Prompt，注入 page 信息 + chunks</li>
 *   <li>调用 LLM（{@link LlmPort#generate}）</li>
 *   <li>解析 JSON 输出为 {@link EnrichedContent}</li>
 * </ol>
 */
public class ContentCondensationService implements ContentCondensationPort {

    private static final Logger log = LoggerFactory.getLogger(ContentCondensationService.class);
    private static final String GEN_TYPE = "CONDENSATION";
    private static final String STRATEGY = "SINGLE";
    private static final String LANGUAGE = "ZH";

    private final PromptTemplatePort promptTemplatePort;
    private final PromptRenderService promptRenderService;
    private final LlmPort llmPort;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ContentCondensationService(PromptTemplatePort promptTemplatePort,
                                       PromptRenderService promptRenderService,
                                       LlmPort llmPort) {
        this.promptTemplatePort = promptTemplatePort;
        this.promptRenderService = promptRenderService;
        this.llmPort = llmPort;
    }

    @Override
    public EnrichedContent condense(OutlinePage page,
                                     List<RetrievedChunk> chunks,
                                     String targetAudience,
                                     String modelId) {
        log.info("[Condensation] pageId={} headline='{}' chunks={}",
                page.getPageId(), page.getHeadline(), chunks.size());

        // 1. Load template
        Optional<PromptTemplate> templateOpt =
                promptTemplatePort.findActiveTemplate(GEN_TYPE, STRATEGY, LANGUAGE);
        if (templateOpt.isEmpty()) {
            log.error("[Condensation] No active template found for {}/{}/{}", GEN_TYPE, STRATEGY, LANGUAGE);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "内容浓缩 Prompt 模板未配置，请检查 prompt_template 表");
        }
        PromptTemplate template = templateOpt.get();

        // 2. Build template variables
        Map<String, Object> vars = buildVariables(page, chunks, targetAudience);

        // 3. Render prompt
        String userPrompt = promptRenderService.render(template.getUserTemplate(), vars);
        String systemPrompt = (template.getSystemTemplate() != null && !template.getSystemTemplate().isBlank())
                ? template.getSystemTemplate()
                : "你是 PPT 内容撰写专家，请严格按照 JSON 格式输出。";

        // 4. Call LLM
        String rawResponse = llmPort.generate(systemPrompt, userPrompt, ModelProvider.DEEPSEEK, modelId);
        log.debug("[Condensation] LLM raw response (first 200 chars): {}",
                rawResponse.length() > 200 ? rawResponse.substring(0, 200) : rawResponse);

        // 5. Parse JSON
        return parseResponse(rawResponse, page.getPageId());
    }

    // ----------------------------------------------------------------
    // Private helpers
    // ----------------------------------------------------------------

    private Map<String, Object> buildVariables(OutlinePage page,
                                                List<RetrievedChunk> chunks,
                                                String targetAudience) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("pageHeadline", page.getHeadline());
        vars.put("targetAudience", targetAudience != null ? targetAudience : "通用受众");
        vars.put("chunkCount", chunks.size());

        // Format keyPoints as numbered list
        List<String> kps = page.getKeyPoints();
        StringBuilder kpList = new StringBuilder();
        for (int i = 0; i < kps.size(); i++) {
            kpList.append((i + 1)).append(". ").append(kps.get(i)).append("\n");
        }
        vars.put("keyPointsList", kpList.toString().trim());

        // Format chunks as "[来源N] fileName\n内容...\n\n"
        StringBuilder chunksText = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            RetrievedChunk c = chunks.get(i);
            chunksText.append("[来源").append(i + 1).append("] ")
                      .append(c.getFileName() != null ? c.getFileName() : "unknown").append("\n")
                      .append(c.getChunkText()).append("\n\n");
        }
        vars.put("retrievedChunks", chunksText.toString().trim());

        return vars;
    }

    private EnrichedContent parseResponse(String rawResponse, String pageId) {
        // Strip potential code block markers
        String json = rawResponse.trim();
        if (json.startsWith("```")) {
            int start = json.indexOf('\n');
            int end = json.lastIndexOf("```");
            if (start > 0 && end > start) {
                json = json.substring(start + 1, end).trim();
            }
        }

        try {
            Map<String, Object> parsed = objectMapper.readValue(json, new TypeReference<>() {});

            EnrichedContent result = new EnrichedContent();

            // enrichedText
            result.setEnrichedText((String) parsed.get("enrichedText"));

            // keyPointsEnriched
            Object kpeRaw = parsed.get("keyPointsEnriched");
            if (kpeRaw instanceof List<?> kpeList) {
                List<EnrichedContent.KeyPointEnriched> kpes = kpeList.stream()
                        .filter(item -> item instanceof Map<?, ?>)
                        .map(item -> {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> m = (Map<String, Object>) item;
                            EnrichedContent.KeyPointEnriched kpe = new EnrichedContent.KeyPointEnriched();
                            kpe.setOriginal((String) m.get("original"));
                            kpe.setExpanded((String) m.get("expanded"));
                            return kpe;
                        })
                        .collect(Collectors.toList());
                result.setKeyPointsEnriched(kpes);
            }

            // citations
            Object citRaw = parsed.get("citations");
            if (citRaw instanceof List<?> citList) {
                List<EnrichedContent.Citation> citations = citList.stream()
                        .filter(item -> item instanceof Map<?, ?>)
                        .map(item -> {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> m = (Map<String, Object>) item;
                            EnrichedContent.Citation cit = new EnrichedContent.Citation();
                            cit.setIndex(m.get("index") instanceof Number n ? n.intValue() : 0);
                            cit.setSource((String) m.get("source"));
                            cit.setChunkId((String) m.get("chunkId"));
                            cit.setRelevance((String) m.getOrDefault("relevance", "medium"));
                            return cit;
                        })
                        .collect(Collectors.toList());
                result.setCitations(citations);
            }

            log.info("[Condensation] Parsed OK pageId={} enrichedTextLen={}",
                    pageId, result.getEnrichedText() != null ? result.getEnrichedText().length() : 0);
            return result;

        } catch (Exception e) {
            log.error("[Condensation] JSON parse failed for pageId={}: {}", pageId, e.getMessage());
            // Fallback: return raw text as enrichedText
            EnrichedContent fallback = new EnrichedContent();
            fallback.setEnrichedText(rawResponse);
            return fallback;
        }
    }
}

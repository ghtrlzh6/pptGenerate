package com.ppt.domain.service;

import com.ppt.common.enums.ModelProvider;
import com.ppt.domain.model.EnrichedContent;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.PromptTemplate;
import com.ppt.domain.model.RetrievedChunk;
import com.ppt.domain.port.ContentCondensationPort;
import com.ppt.domain.port.LlmPort;
import com.ppt.domain.port.PromptTemplatePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Session 4.4 验证测试：
 * 单元测试（mock LLM）验证 ContentCondensationService 输出 JSON 能正确解析为 EnrichedContent。
 */
@ExtendWith(MockitoExtension.class)
class ContentCondensationServiceTest {

    @Mock
    private PromptTemplatePort promptTemplatePort;

    @Mock
    private LlmPort llmPort;

    private ContentCondensationPort condensationService;

    // LLM mock response — valid JSON with all expected fields
    private static final String MOCK_LLM_RESPONSE =
            "{\n"
            + "  \"enrichedText\": \"AI is reshaping healthcare. Diagnostic accuracy has reached 95%+.\",\n"
            + "  \"keyPointsEnriched\": [\n"
            + "    {\"original\": \"AI diagnostic accuracy surpasses humans\",\n"
            + "     \"expanded\": \"McKinsey 2024 reports AI imaging reaches 97.3% vs radiologists avg 92%.\"}\n"
            + "  ],\n"
            + "  \"citations\": [\n"
            + "    {\"index\": 1, \"source\": \"ai_healthcare_report.pdf\","
            + "     \"chunkId\": \"chunk-abc123\", \"relevance\": \"high\"}\n"
            + "  ]\n"
            + "}";

    private static final String USER_TEMPLATE =
            "headline: ${pageHeadline}\\naudience: ${targetAudience}\\nkp: ${keyPointsList}\\nchunks: ${retrievedChunks}";

    @BeforeEach
    void setUp() {
        PromptRenderService renderService = new PromptRenderService();
        condensationService = new ContentCondensationService(
                promptTemplatePort, renderService, llmPort);
    }

    private PromptTemplate buildTemplate() {
        PromptTemplate template = new PromptTemplate();
        template.setTemplateId("tpl-001");
        template.setGenType("CONDENSATION");
        template.setPromptStrategy("SINGLE");
        template.setLanguage("ZH");
        template.setSystemTemplate("You are a PPT content expert.");
        template.setUserTemplate(USER_TEMPLATE);
        template.setActive(true);
        template.setVersion(1);
        return template;
    }

    @Test
    @DisplayName("Session 4.4: mock LLM returns valid JSON -> EnrichedContent parsed correctly")
    void condense_withMockedLlm_parsesEnrichedContentCorrectly() {
        // Given
        when(promptTemplatePort.findActiveTemplate("CONDENSATION", "SINGLE", "ZH"))
                .thenReturn(Optional.of(buildTemplate()));
        when(llmPort.generate(anyString(), anyString(), any(ModelProvider.class), anyString()))
                .thenReturn(MOCK_LLM_RESPONSE);

        OutlinePage page = OutlinePage.of(
                "page-001", "chapter-001", "project-001",
                1, "AI in Medical Diagnosis",
                List.of("AI accuracy surpasses humans", "Remote monitoring reduces hospitalization"));

        List<RetrievedChunk> chunks = List.of(
                new RetrievedChunk("chunk-abc123",
                        "McKinsey report: AI imaging accuracy reaches 97%.",
                        0.92, "doc-001", "ai_healthcare_report.pdf"));

        // When
        EnrichedContent result = condensationService.condense(
                page, chunks, "Healthcare professionals", "deepseek-chat");

        // Then
        assertNotNull(result, "Result must not be null");
        assertNotNull(result.getEnrichedText(), "enrichedText must not be null");
        assertTrue(result.getEnrichedText().contains("AI"), "enrichedText should contain 'AI'");

        assertNotNull(result.getKeyPointsEnriched(), "keyPointsEnriched must not be null");
        assertEquals(1, result.getKeyPointsEnriched().size(), "Should have 1 key point enriched");

        EnrichedContent.KeyPointEnriched kpe = result.getKeyPointsEnriched().get(0);
        assertNotNull(kpe.getOriginal(), "original must not be null");
        assertNotNull(kpe.getExpanded(), "expanded must not be null");
        assertTrue(kpe.getExpanded().length() > 10, "expanded text should be detailed");

        assertNotNull(result.getCitations(), "citations must not be null");
        assertFalse(result.getCitations().isEmpty(), "citations should not be empty");
        EnrichedContent.Citation citation = result.getCitations().get(0);
        assertEquals(1, citation.getIndex(), "citation index should be 1");
        assertEquals("ai_healthcare_report.pdf", citation.getSource(), "citation source should match");
        assertEquals("high", citation.getRelevance(), "citation relevance should be high");

        verify(llmPort, times(1))
                .generate(anyString(), anyString(), any(ModelProvider.class), anyString());
    }

    @Test
    @DisplayName("Session 4.4: JSON wrapped in code block markers is parsed correctly")
    void condense_withCodeBlockInResponse_parsesCorrectly() {
        // Given
        when(promptTemplatePort.findActiveTemplate("CONDENSATION", "SINGLE", "ZH"))
                .thenReturn(Optional.of(buildTemplate()));

        String wrappedResponse = "```json\n" + MOCK_LLM_RESPONSE + "\n```";
        when(llmPort.generate(anyString(), anyString(), any(ModelProvider.class), anyString()))
                .thenReturn(wrappedResponse);

        OutlinePage page = OutlinePage.of("p1", "c1", "proj1", 1, "Blockchain Basics",
                List.of("Distributed ledger", "Consensus mechanism"));

        // When
        EnrichedContent result = condensationService.condense(
                page, List.of(), "General audience", "deepseek-chat");

        // Then
        assertNotNull(result.getEnrichedText(), "Code-block wrapped JSON should be parsed");
        assertFalse(result.getEnrichedText().startsWith("```"),
                "Parsed result must not contain code block markers");
        assertTrue(result.getEnrichedText().contains("AI"),
                "enrichedText should contain expected content");
    }

    @Test
    @DisplayName("Session 4.4: Empty chunks trigger LLM call with empty chunk section")
    void condense_withEmptyChunks_callsLlmAndParsesResult() {
        // Given
        when(promptTemplatePort.findActiveTemplate("CONDENSATION", "SINGLE", "ZH"))
                .thenReturn(Optional.of(buildTemplate()));

        String minimalResponse =
                "{\"enrichedText\": \"General knowledge content\","
                + " \"keyPointsEnriched\": [],"
                + " \"citations\": []}";
        when(llmPort.generate(anyString(), anyString(), any(ModelProvider.class), anyString()))
                .thenReturn(minimalResponse);

        OutlinePage page = OutlinePage.of("p1", "c1", "proj1", 1, "Blockchain",
                List.of("Distributed ledger", "Consensus"));

        // When
        EnrichedContent result = condensationService.condense(
                page, List.of(), null, "deepseek-chat");

        // Then
        assertNotNull(result);
        assertEquals("General knowledge content", result.getEnrichedText());
        assertNotNull(result.getKeyPointsEnriched());
        assertTrue(result.getKeyPointsEnriched().isEmpty());
    }

    @Test
    @DisplayName("Session 4.4: Missing template throws BusinessException")
    void condense_withMissingTemplate_throwsBusinessException() {
        // Given
        when(promptTemplatePort.findActiveTemplate("CONDENSATION", "SINGLE", "ZH"))
                .thenReturn(Optional.empty());

        OutlinePage page = OutlinePage.of("p1", "c1", "proj1", 1, "Test",
                List.of("point1"));

        // When / Then
        assertThrows(com.ppt.common.exception.BusinessException.class,
                () -> condensationService.condense(page, List.of(), null, "deepseek-chat"),
                "Missing template should throw BusinessException");
    }
}

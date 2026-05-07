package com.ppt.infrastructure.llm.service;

import com.ppt.common.enums.ModelProvider;
import com.ppt.common.exception.LlmOutputException;
import com.ppt.domain.port.LlmOutputValidatorPort;
import com.ppt.domain.port.LlmPort;
import com.ppt.domain.service.LlmRetryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 单元测试：{@link LlmRetryService}（领域服务，在 llm-adapter 模块中运行）
 *
 * <p>验证重试逻辑：mock LLM 返回非法 JSON → 验证第1次追加纠错提示、第2次字符串清洗，
 * 第3次（第2次重试）后仍失败时抛出 {@link LlmOutputException}。
 */
class LlmRetryServiceTest {

    private LlmPort llmPort;
    private LlmOutputValidatorPort validator;
    private LlmRetryService retryService;

    private static final String SYSTEM_PROMPT = "system";
    private static final String USER_PROMPT   = "user";
    private static final String INVALID_JSON  = "not a valid json at all";
    private static final String VALID_JSON    = "{\"chapters\":[{\"order\":1,\"title\":\"ch1\",\"pages\":[{\"order\":1,\"headline\":\"h\",\"keyPoints\":[\"k\"]}]}]}";

    @BeforeEach
    void setUp() {
        llmPort      = Mockito.mock(LlmPort.class);
        validator    = Mockito.mock(LlmOutputValidatorPort.class);
        retryService = new LlmRetryService(llmPort, validator);
    }

    // ----------------------------------------------------------------
    // 场景 1：第1次重试成功（追加纠错提示后 LLM 返回合法 JSON）
    // ----------------------------------------------------------------
    @Test
    @DisplayName("第1次重试（追加纠错提示）成功后返回合法JSON")
    void retry1_success_when_llm_returns_valid_json_on_first_retry() {
        when(llmPort.generateOutlineRaw(any(), any(), any(), any(), anyDouble(), anyDouble()))
            .thenReturn(VALID_JSON);
        when(validator.validate(VALID_JSON))
            .thenReturn(LlmOutputValidatorPort.ValidationResult.valid());

        String result = retryService.retryWithCorrection(
                SYSTEM_PROMPT, USER_PROMPT,
                ModelProvider.DEEPSEEK, "deepseek-chat",
                0.7, 0.9, INVALID_JSON);

        assertThat(result).isEqualTo(VALID_JSON);
        verify(llmPort, times(1)).generateOutlineRaw(any(), any(), any(), any(), anyDouble(), anyDouble());
    }

    // ----------------------------------------------------------------
    // 场景 2：第1次重试返回 ```json 包裹的 JSON，第2次重试（清洗后）通过
    // ----------------------------------------------------------------
    @Test
    @DisplayName("第1次重试失败，第2次重试（字符串清洗后）通过")
    void retry2_success_after_string_cleaning() {
        String wrappedJson = "```json\n" + VALID_JSON + "\n```";
        String cleaned     = VALID_JSON;

        when(llmPort.generateOutlineRaw(any(), any(), any(), any(), anyDouble(), anyDouble()))
            .thenReturn(wrappedJson);
        when(validator.validate(wrappedJson))
            .thenReturn(LlmOutputValidatorPort.ValidationResult.invalid("JSON parse error"));
        when(validator.validate(cleaned))
            .thenReturn(LlmOutputValidatorPort.ValidationResult.valid());

        String result = retryService.retryWithCorrection(
                SYSTEM_PROMPT, USER_PROMPT,
                ModelProvider.DEEPSEEK, "deepseek-chat",
                0.7, 0.9, INVALID_JSON);

        assertThat(result).isEqualTo(cleaned);
    }

    // ----------------------------------------------------------------
    // 场景 3：两次重试均失败 → 抛出 LlmOutputException
    // ----------------------------------------------------------------
    @Test
    @DisplayName("两次重试均失败后抛出 LlmOutputException")
    void throws_LlmOutputException_after_two_failed_retries() {
        when(llmPort.generateOutlineRaw(any(), any(), any(), any(), anyDouble(), anyDouble()))
            .thenReturn(INVALID_JSON);
        when(validator.validate(any()))
            .thenReturn(LlmOutputValidatorPort.ValidationResult.invalid("invalid json"));

        assertThatThrownBy(() ->
            retryService.retryWithCorrection(
                    SYSTEM_PROMPT, USER_PROMPT,
                    ModelProvider.DEEPSEEK, "deepseek-chat",
                    0.7, 0.9, INVALID_JSON))
            .isInstanceOf(LlmOutputException.class)
            .hasMessageContaining("retries");

        verify(llmPort, times(1)).generateOutlineRaw(any(), any(), any(), any(), anyDouble(), anyDouble());
    }

    // ----------------------------------------------------------------
    // 场景 4：第1次重试时确认追加了纠错提示
    // ----------------------------------------------------------------
    @Test
    @DisplayName("第1次重试的 userPrompt 必须包含纠错提示")
    void first_retry_appends_correction_hint_to_user_prompt() {
        when(llmPort.generateOutlineRaw(any(), any(), any(), any(), anyDouble(), anyDouble()))
            .thenReturn(INVALID_JSON);
        when(validator.validate(any()))
            .thenReturn(LlmOutputValidatorPort.ValidationResult.invalid("invalid"));

        assertThatThrownBy(() ->
            retryService.retryWithCorrection(
                    SYSTEM_PROMPT, USER_PROMPT,
                    ModelProvider.DEEPSEEK, "deepseek-chat",
                    0.7, 0.9, INVALID_JSON));

        verify(llmPort).generateOutlineRaw(
                eq(SYSTEM_PROMPT),
                contains(LlmRetryService.CORRECTION_HINT),
                eq(ModelProvider.DEEPSEEK),
                eq("deepseek-chat"),
                eq(0.7), eq(0.9));
    }

    // ----------------------------------------------------------------
    // cleanJson 静态方法单元测试
    // ----------------------------------------------------------------
    @Test
    @DisplayName("cleanJson：去除 ```json 包裹")
    void cleanJson_removes_markdown_code_block() {
        String input  = "```json\n{\"chapters\":[]}\n```";
        String result = LlmRetryService.cleanJson(input);
        assertThat(result).isEqualTo("{\"chapters\":[]}");
    }

    @Test
    @DisplayName("cleanJson：去除 ``` 包裹（无语言标注）")
    void cleanJson_removes_backtick_block_without_language() {
        String input  = "```\n{\"chapters\":[]}\n```";
        String result = LlmRetryService.cleanJson(input);
        assertThat(result).isEqualTo("{\"chapters\":[]}");
    }

    @Test
    @DisplayName("cleanJson：原始合法 JSON 不被修改")
    void cleanJson_leaves_plain_json_unchanged() {
        String input  = "{\"chapters\":[]}";
        String result = LlmRetryService.cleanJson(input);
        assertThat(result).isEqualTo(input);
    }
}

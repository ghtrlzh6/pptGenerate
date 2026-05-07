package com.ppt.domain.service;

import com.ppt.common.enums.ModelProvider;
import com.ppt.common.exception.LlmOutputException;
import com.ppt.domain.port.LlmOutputValidatorPort;
import com.ppt.domain.port.LlmOutputValidatorPort.ValidationResult;
import com.ppt.domain.port.LlmPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 领域服务：LLM 重试服务，封装大纲生成的失败重试逻辑。
 *
 * <p>重试规则（来自 docs/dev-phases.md Session 1.3）：
 * <ol>
 *   <li>首次调用失败 → 在 User Prompt 末尾追加纠错提示后重试（第1次重试）</li>
 *   <li>第1次重试仍失败 → 对原始响应做字符串清洗后尝试重新解析（第2次重试）</li>
 *   <li>第2次重试仍失败 → 抛出 {@link LlmOutputException}</li>
 * </ol>
 *
 * <p>不依赖 Spring，可在单元测试中直接实例化。
 */
public class LlmRetryService {

    private static final Logger log = LoggerFactory.getLogger(LlmRetryService.class);

    /** 纠错提示，追加到 User Prompt 末尾作为第1次重试 */
    public static final String CORRECTION_HINT =
            "\n\n你的上次输出不是合法JSON，请直接输出JSON，不要有任何前缀或后缀。";

    private final LlmPort llmPort;
    private final LlmOutputValidatorPort validator;

    public LlmRetryService(LlmPort llmPort, LlmOutputValidatorPort validator) {
        this.llmPort = llmPort;
        this.validator = validator;
    }

    /**
     * 带重试的大纲生成。首次调用由调用方完成，此方法处理已失败后的重试。
     *
     * @param systemPrompt      系统提示词（原始）
     * @param userPrompt        用户提示词（原始）
     * @param modelProvider     模型提供商
     * @param modelId           模型版本
     * @param temperature       采样温度
     * @param topP              top-p 参数
     * @param firstRawResponse  首次调用的原始 LLM 输出（已校验失败）
     * @return 校验通过的 JSON 字符串
     * @throws LlmOutputException 重试2次后仍然失败
     */
    public String retryWithCorrection(String systemPrompt,
                                      String userPrompt,
                                      ModelProvider modelProvider,
                                      String modelId,
                                      double temperature,
                                      double topP,
                                      String firstRawResponse) {
        // ---- 第1次重试：追加纠错提示 ----
        String correctedUserPrompt = userPrompt + CORRECTION_HINT;
        log.warn("[LlmRetry] attempt=1, provider={}, modelId={}, appending correction hint",
                modelProvider, modelId);
        String retry1Response = llmPort.generateOutlineRaw(
                systemPrompt, correctedUserPrompt, modelProvider, modelId, temperature, topP);

        ValidationResult result1 = validator.validate(retry1Response);
        if (result1.isValid()) {
            log.info("[LlmRetry] attempt=1 succeeded");
            return retry1Response;
        }
        log.warn("[LlmRetry] attempt=1 still invalid: {}", result1.getErrorMessage());

        // ---- 第2次重试：字符串清洗后再次校验 ----
        String cleaned = cleanJson(retry1Response);
        ValidationResult result2 = validator.validate(cleaned);
        if (result2.isValid()) {
            log.info("[LlmRetry] attempt=2 succeeded after string cleaning");
            return cleaned;
        }
        log.error("[LlmRetry] attempt=2 still invalid: {}", result2.getErrorMessage());

        // ---- 超出重试上限 ----
        throw new LlmOutputException(retry1Response,
                "LLM output failed JSON Schema validation after 2 retries. Last error: "
                + result2.getErrorMessage());
    }

    // ----------------------------------------------------------------
    // 字符串清洗：去除 ```json ... ``` 包裹、BOM、多余空行
    // ----------------------------------------------------------------
    public static String cleanJson(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        // 去除 BOM
        if (s.startsWith("\uFEFF")) {
            s = s.substring(1).trim();
        }
        // 去除 ```json ... ``` 或 ``` ... ```
        if (s.startsWith("```")) {
            int firstNewline = s.indexOf('\n');
            if (firstNewline >= 0) {
                s = s.substring(firstNewline + 1);
            }
            if (s.endsWith("```")) {
                s = s.substring(0, s.lastIndexOf("```"));
            }
            s = s.trim();
        }
        return s;
    }
}

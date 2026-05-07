package com.ppt.common.exception;

/**
 * LLM 输出异常：JSON 校验失败重试超限后抛出
 */
public class LlmOutputException extends BusinessException {

    private final String rawResponse;

    public LlmOutputException(String rawResponse) {
        super(ErrorCode.LLM_OUTPUT_INVALID,
              "LLM output failed JSON Schema validation after maximum retries");
        this.rawResponse = rawResponse;
    }

    public LlmOutputException(String rawResponse, String message) {
        super(ErrorCode.LLM_OUTPUT_INVALID, message);
        this.rawResponse = rawResponse;
    }

    public String getRawResponse() {
        return rawResponse;
    }
}

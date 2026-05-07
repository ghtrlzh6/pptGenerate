package com.ppt.domain.port;

/**
 * 端口接口：LLM 输出 JSON 校验
 * 由基础设施层（llm-adapter）的 OutlineJsonSchemaValidator 实现。
 * 领域层通过此接口完成大纲 JSON 结构校验，不感知具体校验库。
 */
public interface LlmOutputValidatorPort {

    /**
     * 校验 LLM 输出的 JSON 字符串是否符合大纲结构约束。
     *
     * @param rawJson LLM 返回的原始字符串
     * @return 校验结果
     */
    ValidationResult validate(String rawJson);

    // ----------------------------------------------------------------
    // 校验结果（Value Object）
    // ----------------------------------------------------------------
    class ValidationResult {
        private final boolean valid;
        private final String errorMessage;

        private ValidationResult(boolean valid, String errorMessage) {
            this.valid = valid;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult valid() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult invalid(String errorMessage) {
            return new ValidationResult(false, errorMessage);
        }

        public boolean isValid() { return valid; }
        public String getErrorMessage() { return errorMessage; }
    }
}

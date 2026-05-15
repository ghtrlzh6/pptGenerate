package com.ppt.common.exception;

public enum ErrorCode {
    PARAM_INVALID(40001, "Parameter validation failed"),
    PROJECT_NOT_FOUND(40401, "Project not found"),
    OUTLINE_NOT_GENERATED(40402, "Outline not generated"),
    DOCUMENT_NOT_FOUND(40403, "Document not found"),
    RESOURCE_NOT_FOUND(40404, "Resource not found"),
    JOB_NOT_FOUND(40405, "Job not found"),
    LLM_RATE_LIMITED(42901, "LLM rate limited"),
    LLM_CALL_FAILED(50001, "LLM call failed"),
    VECTOR_STORE_ERROR(50002, "Vector store error"),
    LLM_OUTPUT_INVALID(50003, "LLM output JSON schema invalid"),
    TEMPLATE_RENDER_FAILED(50004, "Prompt template render failed"),
    INTERNAL_ERROR(50099, "Internal server error");

    private final int code;
    private final String defaultMessage;

    ErrorCode(int code, String defaultMessage) {
        this.code = code;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}

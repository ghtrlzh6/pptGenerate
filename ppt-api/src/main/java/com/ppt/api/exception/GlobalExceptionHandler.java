package com.ppt.api.exception;

import com.ppt.api.dto.response.ApiResponse;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全局异常处理器：将业务异常和校验异常统一映射到 ApiResponse 错误格式。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex,
                                                             HttpServletRequest request) {
        log.warn("[GlobalExceptionHandler] BusinessException: code={}, msg={}, path={}",
                ex.getErrorCode().getCode(), ex.getMessage(), request.getRequestURI());
        int httpStatus = resolveHttpStatus(ex.getErrorCode());
        return ResponseEntity.status(httpStatus)
                .body(ApiResponse.error(ex.getErrorCode().getCode(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("[GlobalExceptionHandler] Validation failed: {}", message);
        return ResponseEntity.badRequest()
                .body(ApiResponse.error(ErrorCode.PARAM_INVALID.getCode(), message));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception ex,
                                                            HttpServletRequest request) {
        log.error("[GlobalExceptionHandler] Unexpected error, path={}", request.getRequestURI(), ex);
        return ResponseEntity.internalServerError()
                .body(ApiResponse.error(ErrorCode.INTERNAL_ERROR.getCode(), "Internal server error"));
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

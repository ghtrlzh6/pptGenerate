package com.ppt.application.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE Emitter 注册表：管理 jobId → SseEmitter 的映射，支持超时清理。
 *
 * <p>约定（来自 docs/conventions.md §5）：
 * <ul>
 *   <li>超时时间：5 分钟（大于最长任务时间）</li>
 *   <li>完成/超时后自动从 Map 中移除</li>
 *   <li>推送时捕获 IOException，自动清理已断开的连接</li>
 * </ul>
 */
@Component
public class SseEmitterRegistry {

    private static final Logger log = LoggerFactory.getLogger(SseEmitterRegistry.class);
    private static final long SSE_TIMEOUT_MS = 5 * 60 * 1000L;

    private final Map<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    /**
     * 为指定 jobId 创建并注册一个新的 SseEmitter。
     * 若该 jobId 已存在，旧的 emitter 将被替换。
     */
    public SseEmitter create(String jobId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emitters.put(jobId, emitter);
        emitter.onCompletion(() -> emitters.remove(jobId));
        emitter.onTimeout(() -> {
            emitters.remove(jobId);
            emitter.complete();
        });
        emitter.onError(e -> emitters.remove(jobId));
        return emitter;
    }

    /**
     * 推送进度事件（event: PROGRESS）
     */
    public void sendProgress(String jobId, int progress, String message, String stage) {
        SseEmitter emitter = emitters.get(jobId);
        if (emitter == null) return;
        try {
            Map<String, Object> data = Map.of(
                    "jobId", jobId,
                    "stage", stage,
                    "progress", progress,
                    "message", message
            );
            emitter.send(SseEmitter.event()
                    .name("PROGRESS")
                    .data(data, MediaType.APPLICATION_JSON));
        } catch (IOException e) {
            log.warn("[SSE] Failed to send progress to jobId={}, removing emitter", jobId);
            emitters.remove(jobId);
        }
    }

    /**
     * 推送完成事件（event: DONE），并关闭连接
     */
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
            log.warn("[SSE] Failed to send DONE to jobId={}", jobId);
        } finally {
            emitters.remove(jobId);
        }
    }

    /**
     * 推送错误事件（event: ERROR），并关闭连接
     */
    public void sendError(String jobId, int errorCode, String message) {
        SseEmitter emitter = emitters.get(jobId);
        if (emitter == null) return;
        try {
            emitter.send(SseEmitter.event()
                    .name("ERROR")
                    .data(Map.of("jobId", jobId, "stage", "ERROR",
                            "errorCode", errorCode, "message", message),
                            MediaType.APPLICATION_JSON));
            emitter.completeWithError(new RuntimeException(message));
        } catch (IOException e) {
            log.warn("[SSE] Failed to send ERROR to jobId={}", jobId);
        } finally {
            emitters.remove(jobId);
        }
    }
}

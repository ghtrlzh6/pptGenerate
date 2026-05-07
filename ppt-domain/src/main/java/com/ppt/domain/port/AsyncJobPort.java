package com.ppt.domain.port;

import java.util.Map;

/**
 * 端口接口：异步任务管理
 * 由基础设施层（persistence-adapter / cache-adapter）实现，
 * 封装 async_job 表的持久化和 Redis 进度缓存逻辑。
 */
public interface AsyncJobPort {

    /**
     * 创建一个新的异步任务记录
     *
     * @param jobId     任务 UUID
     * @param jobType   任务类型（如 OUTLINE_GENERATION / DOC_INDEX / CONTENT_ENRICH / EVALUATION）
     * @param projectId 关联项目 UUID
     * @return 创建后的任务 ID
     */
    String createJob(String jobId, String jobType, String projectId);

    /**
     * 更新任务状态
     *
     * @param jobId  任务 UUID
     * @param status 新状态（QUEUED / RUNNING / COMPLETED / FAILED / CANCELLED）
     */
    void updateJobStatus(String jobId, JobStatus status);

    /**
     * 更新任务进度
     *
     * @param jobId    任务 UUID
     * @param progress 进度值 [0, 100]
     * @param message  进度描述信息
     */
    void updateProgress(String jobId, int progress, String message);

    /**
     * 记录任务失败原因
     *
     * @param jobId        任务 UUID
     * @param errorMessage 错误信息
     * @param errorDetail  详细堆栈或上下文（可选）
     */
    void markFailed(String jobId, String errorMessage, String errorDetail);

    /**
     * 根据任务 ID 查询当前进度信息（从 Redis 快速读取）
     *
     * @param jobId 任务 UUID
     * @return 进度 Map，包含 status / progress / message 等字段；任务不存在时返回 null
     */
    Map<String, Object> getProgress(String jobId);

    /**
     * 任务状态枚举（与 async_job 表 status 字段保持一致）
     */
    enum JobStatus {
        QUEUED,
        RUNNING,
        COMPLETED,
        FAILED,
        CANCELLED
    }
}

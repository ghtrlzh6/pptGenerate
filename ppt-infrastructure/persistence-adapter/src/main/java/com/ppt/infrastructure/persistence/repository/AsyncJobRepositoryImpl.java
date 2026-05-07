package com.ppt.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ppt.domain.port.AsyncJobPort;
import com.ppt.infrastructure.persistence.dataobject.AsyncJobDO;
import com.ppt.infrastructure.persistence.mapper.AsyncJobMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 持久化适配器：实现领域端口 {@link AsyncJobPort}
 * 持久化 async_job 表，进度信息也保存至 DB。
 */
@Repository
public class AsyncJobRepositoryImpl implements AsyncJobPort {

    private final AsyncJobMapper asyncJobMapper;

    public AsyncJobRepositoryImpl(AsyncJobMapper asyncJobMapper) {
        this.asyncJobMapper = asyncJobMapper;
    }

    @Override
    public String createJob(String jobId, String jobType, String projectId) {
        AsyncJobDO job = new AsyncJobDO();
        job.setJobId(jobId);
        job.setJobType(jobType);
        job.setProjectId(projectId);
        job.setStatus(JobStatus.QUEUED.name());
        job.setProgressPct(0);
        job.setFailedItems(0);
        job.setCreatedAt(LocalDateTime.now());
        asyncJobMapper.insert(job);
        return jobId;
    }

    @Override
    public void updateJobStatus(String jobId, JobStatus status) {
        LambdaUpdateWrapper<AsyncJobDO> update = new LambdaUpdateWrapper<AsyncJobDO>()
                .eq(AsyncJobDO::getJobId, jobId)
                .set(AsyncJobDO::getStatus, status.name());

        if (status == JobStatus.RUNNING) {
            update.set(AsyncJobDO::getStartedAt, LocalDateTime.now());
        } else if (status == JobStatus.COMPLETED || status == JobStatus.FAILED || status == JobStatus.CANCELLED) {
            update.set(AsyncJobDO::getCompletedAt, LocalDateTime.now());
        }
        asyncJobMapper.update(null, update);
    }

    @Override
    public void updateProgress(String jobId, int progress, String message) {
        asyncJobMapper.update(null,
                new LambdaUpdateWrapper<AsyncJobDO>()
                        .eq(AsyncJobDO::getJobId, jobId)
                        .set(AsyncJobDO::getProgressPct, progress)
                        .set(AsyncJobDO::getProgressDetail, message));
    }

    @Override
    public void markFailed(String jobId, String errorMessage, String errorDetail) {
        asyncJobMapper.update(null,
                new LambdaUpdateWrapper<AsyncJobDO>()
                        .eq(AsyncJobDO::getJobId, jobId)
                        .set(AsyncJobDO::getStatus, JobStatus.FAILED.name())
                        .set(AsyncJobDO::getErrorMessage, errorMessage)
                        .set(AsyncJobDO::getCompletedAt, LocalDateTime.now()));
    }

    @Override
    public Map<String, Object> getProgress(String jobId) {
        AsyncJobDO job = asyncJobMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AsyncJobDO>()
                        .eq(AsyncJobDO::getJobId, jobId));
        if (job == null) return null;

        Map<String, Object> result = new HashMap<>();
        result.put("status", job.getStatus());
        result.put("progress", job.getProgressPct());
        result.put("message", job.getProgressDetail());
        return result;
    }
}

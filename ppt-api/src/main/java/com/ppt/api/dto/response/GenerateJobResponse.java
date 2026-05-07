package com.ppt.api.dto.response;

/**
 * 大纲生成任务创建响应 DTO
 */
public class GenerateJobResponse {

    private String jobId;
    private String status;
    private String streamUrl;

    public static GenerateJobResponse of(String jobId, String projectId) {
        GenerateJobResponse r = new GenerateJobResponse();
        r.jobId = jobId;
        r.status = "QUEUED";
        r.streamUrl = "/api/v1/projects/" + projectId + "/outlines/generate/stream?jobId=" + jobId;
        return r;
    }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getStreamUrl() { return streamUrl; }
    public void setStreamUrl(String streamUrl) { this.streamUrl = streamUrl; }
}

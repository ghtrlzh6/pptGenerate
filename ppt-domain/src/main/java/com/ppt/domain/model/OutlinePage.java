package com.ppt.domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 领域实体：PPT 页面（幻灯片）
 * 对应数据库表 ppt_page
 * 每章包含 1-8 页
 */
public class OutlinePage {

    /** 页面业务主键（UUID） */
    private String pageId;

    /** 所属章节 UUID */
    private String chapterId;

    /** 所属项目 UUID（冗余字段，便于查询） */
    private String projectId;

    /** 章节内页面顺序（从 1 开始） */
    private int pageOrder;

    /** 页面标题（幻灯片大标题，≤15字） */
    private String headline;

    /**
     * 要点列表，最多 6 条，每条 ≤60 字
     * 持久化时序列化为 JSON 字符串数组
     */
    private List<String> keyPoints = new ArrayList<>();

    /** 页面级演讲者备注 */
    private String speakerNotes;

    /**
     * 内容补全状态
     * PENDING | RETRIEVING | ENRICHED | FAILED
     */
    private ContentStatus contentStatus;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ----------------------------------------------------------------
    // 枚举：页面内容补全状态
    // ----------------------------------------------------------------
    public enum ContentStatus {
        PENDING,
        RETRIEVING,
        ENRICHED,
        FAILED
    }

    // ----------------------------------------------------------------
    // 工厂方法
    // ----------------------------------------------------------------

    public static OutlinePage of(String pageId, String chapterId, String projectId,
                                  int pageOrder, String headline, List<String> keyPoints) {
        OutlinePage page = new OutlinePage();
        page.pageId = pageId;
        page.chapterId = chapterId;
        page.projectId = projectId;
        page.pageOrder = pageOrder;
        page.headline = headline;
        page.keyPoints = keyPoints != null ? new ArrayList<>(keyPoints) : new ArrayList<>();
        page.contentStatus = ContentStatus.PENDING;
        return page;
    }

    // ----------------------------------------------------------------
    // 业务方法
    // ----------------------------------------------------------------

    /** 标记为检索中 */
    public void startRetrieving() {
        this.contentStatus = ContentStatus.RETRIEVING;
    }

    /** 标记为内容已补全 */
    public void markEnriched() {
        this.contentStatus = ContentStatus.ENRICHED;
    }

    /** 标记补全失败 */
    public void markFailed() {
        this.contentStatus = ContentStatus.FAILED;
    }

    /** 是否需要内容补全 */
    public boolean needsEnrichment() {
        return contentStatus == ContentStatus.PENDING
                || contentStatus == ContentStatus.FAILED;
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getPageId() { return pageId; }
    public void setPageId(String pageId) { this.pageId = pageId; }

    public String getChapterId() { return chapterId; }
    public void setChapterId(String chapterId) { this.chapterId = chapterId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public int getPageOrder() { return pageOrder; }
    public void setPageOrder(int pageOrder) { this.pageOrder = pageOrder; }

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public List<String> getKeyPoints() { return keyPoints; }
    public void setKeyPoints(List<String> keyPoints) { this.keyPoints = keyPoints; }

    public String getSpeakerNotes() { return speakerNotes; }
    public void setSpeakerNotes(String speakerNotes) { this.speakerNotes = speakerNotes; }

    public ContentStatus getContentStatus() { return contentStatus; }
    public void setContentStatus(ContentStatus contentStatus) { this.contentStatus = contentStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

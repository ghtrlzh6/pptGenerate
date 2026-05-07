package com.ppt.domain.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 领域实体：PPT 章节
 * 对应数据库表 ppt_chapter
 * 每个项目包含 3-10 个章节
 */
public class OutlineChapter {

    /** 章节业务主键（UUID） */
    private String chapterId;

    /** 所属项目 UUID */
    private String projectId;

    /** 章节顺序（从 1 开始） */
    private int chapterOrder;

    /** 章节标题（≤30字） */
    private String title;

    /** 章节级演讲者备注（≤100字） */
    private String speakerNotes;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 章节下的页面列表 */
    private List<OutlinePage> pages = new ArrayList<>();

    // ----------------------------------------------------------------
    // 工厂方法
    // ----------------------------------------------------------------

    public static OutlineChapter of(String chapterId, String projectId,
                                    int chapterOrder, String title) {
        OutlineChapter chapter = new OutlineChapter();
        chapter.chapterId = chapterId;
        chapter.projectId = projectId;
        chapter.chapterOrder = chapterOrder;
        chapter.title = title;
        return chapter;
    }

    // ----------------------------------------------------------------
    // 业务方法
    // ----------------------------------------------------------------

    /** 添加一页到当前章节 */
    public void addPage(OutlinePage page) {
        this.pages.add(page);
    }

    /** 获取章节内页面数量 */
    public int getPageCount() {
        return this.pages.size();
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getChapterId() { return chapterId; }
    public void setChapterId(String chapterId) { this.chapterId = chapterId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public int getChapterOrder() { return chapterOrder; }
    public void setChapterOrder(int chapterOrder) { this.chapterOrder = chapterOrder; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSpeakerNotes() { return speakerNotes; }
    public void setSpeakerNotes(String speakerNotes) { this.speakerNotes = speakerNotes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<OutlinePage> getPages() { return pages; }
    public void setPages(List<OutlinePage> pages) { this.pages = pages; }
}

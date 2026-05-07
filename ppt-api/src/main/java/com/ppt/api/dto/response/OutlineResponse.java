package com.ppt.api.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 大纲响应 DTO（含章节/页面完整结构）
 */
public class OutlineResponse {

    private String projectId;
    private String promptStrategy;
    private String modelProvider;
    private String modelId;
    private LocalDateTime generatedAt;
    private List<ChapterDto> chapters;

    public static class ChapterDto {
        private String chapterId;
        private int order;
        private String title;
        private String speakerNotes;
        private List<PageDto> pages;

        public String getChapterId() { return chapterId; }
        public void setChapterId(String chapterId) { this.chapterId = chapterId; }
        public int getOrder() { return order; }
        public void setOrder(int order) { this.order = order; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getSpeakerNotes() { return speakerNotes; }
        public void setSpeakerNotes(String speakerNotes) { this.speakerNotes = speakerNotes; }
        public List<PageDto> getPages() { return pages; }
        public void setPages(List<PageDto> pages) { this.pages = pages; }
    }

    public static class PageDto {
        private String pageId;
        private int order;
        private String headline;
        private List<String> keyPoints;
        private String contentStatus;

        public String getPageId() { return pageId; }
        public void setPageId(String pageId) { this.pageId = pageId; }
        public int getOrder() { return order; }
        public void setOrder(int order) { this.order = order; }
        public String getHeadline() { return headline; }
        public void setHeadline(String headline) { this.headline = headline; }
        public List<String> getKeyPoints() { return keyPoints; }
        public void setKeyPoints(List<String> keyPoints) { this.keyPoints = keyPoints; }
        public String getContentStatus() { return contentStatus; }
        public void setContentStatus(String contentStatus) { this.contentStatus = contentStatus; }
    }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getPromptStrategy() { return promptStrategy; }
    public void setPromptStrategy(String promptStrategy) { this.promptStrategy = promptStrategy; }
    public String getModelProvider() { return modelProvider; }
    public void setModelProvider(String modelProvider) { this.modelProvider = modelProvider; }
    public String getModelId() { return modelId; }
    public void setModelId(String modelId) { this.modelId = modelId; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public List<ChapterDto> getChapters() { return chapters; }
    public void setChapters(List<ChapterDto> chapters) { this.chapters = chapters; }
}

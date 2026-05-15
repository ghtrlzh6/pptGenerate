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
        private String enrichedText;
        private List<CitationDto> citations;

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
        public String getEnrichedText() { return enrichedText; }
        public void setEnrichedText(String enrichedText) { this.enrichedText = enrichedText; }
        public List<CitationDto> getCitations() { return citations; }
        public void setCitations(List<CitationDto> citations) { this.citations = citations; }
    }

    public static class CitationDto {
        private int index;
        private String source;
        private String chunkId;
        private String relevance;

        public int getIndex() { return index; }
        public void setIndex(int index) { this.index = index; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public String getChunkId() { return chunkId; }
        public void setChunkId(String chunkId) { this.chunkId = chunkId; }
        public String getRelevance() { return relevance; }
        public void setRelevance(String relevance) { this.relevance = relevance; }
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

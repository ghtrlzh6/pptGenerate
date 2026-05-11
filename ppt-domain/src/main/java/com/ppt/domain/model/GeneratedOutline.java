package com.ppt.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.List;

/**
 * LLM 输出反序列化目标：完整大纲
 * 对应 LLM 返回的 JSON 结构，经 JSON Schema 校验后反序列化为此对象。
 *
 * <p>预期 JSON 结构示例：
 * <pre>
 * {
 *   "title": "碳中和技术路径",
 *   "targetPageCount": 15,
 *   "chapters": [
 *     {
 *       "chapterOrder": 1,
 *       "title": "碳中和背景与政策",
 *       "speakerNotes": "介绍全球碳排放现状与国际协议",
 *       "pages": [
 *         {
 *           "pageOrder": 1,
 *           "headline": "全球碳排放现状",
 *           "keyPoints": ["2023年全球碳排放达历史峰值", "发达国家承诺2050净零排放"],
 *           "speakerNotes": "引用 IEA 最新数据"
 *         }
 *       ]
 *     }
 *   ]
 * }
 * </pre>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class GeneratedOutline {

    /** PPT 标题（LLM 生成，可与用户输入不同） */
    private String title;

    /** LLM 建议的总页数 */
    private int targetPageCount;

    /** 章节列表 */
    private List<GeneratedChapter> chapters = new ArrayList<>();

    // ----------------------------------------------------------------
    // 嵌套类：章节
    // ----------------------------------------------------------------
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GeneratedChapter {

        /** 章节顺序（从 1 开始） */
        private int chapterOrder;

        /** 章节标题（≤30字） */
        private String title;

        /** 章节演讲者备注（≤100字，可选） */
        private String speakerNotes;

        /** 本章页面列表 */
        private List<GeneratedPage> pages = new ArrayList<>();

        public int getChapterOrder() { return chapterOrder; }
        public void setChapterOrder(int chapterOrder) { this.chapterOrder = chapterOrder; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getSpeakerNotes() { return speakerNotes; }
        public void setSpeakerNotes(String speakerNotes) { this.speakerNotes = speakerNotes; }

        public List<GeneratedPage> getPages() { return pages; }
        public void setPages(List<GeneratedPage> pages) { this.pages = pages; }
    }

    // ----------------------------------------------------------------
    // 嵌套类：页面
    // ----------------------------------------------------------------
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GeneratedPage {

        /** 章节内页面顺序（从 1 开始） */
        private int pageOrder;

        /** 页面标题（幻灯片大标题，≤15字） */
        private String headline;

        /**
         * 要点列表（最多 6 条，每条 ≤60 字）
         * JSON Schema 约束：minItems=1, maxItems=6
         */
        private List<String> keyPoints = new ArrayList<>();

        /** 页面演讲者备注（可选） */
        private String speakerNotes;

        public int getPageOrder() { return pageOrder; }
        public void setPageOrder(int pageOrder) { this.pageOrder = pageOrder; }

        public String getHeadline() { return headline; }
        public void setHeadline(String headline) { this.headline = headline; }

        public List<String> getKeyPoints() { return keyPoints; }
        public void setKeyPoints(List<String> keyPoints) { this.keyPoints = keyPoints; }

        public String getSpeakerNotes() { return speakerNotes; }
        public void setSpeakerNotes(String speakerNotes) { this.speakerNotes = speakerNotes; }
    }

    // ----------------------------------------------------------------
    // 业务方法
    // ----------------------------------------------------------------

    /**
     * 统计总页数
     *
     * @return 所有章节页面数之和
     */
    public int totalPageCount() {
        return chapters.stream()
                .mapToInt(c -> c.getPages().size())
                .sum();
    }

    /**
     * 统计章节数
     *
     * @return 章节数量
     */
    public int chapterCount() {
        return chapters.size();
    }

    /**
     * 基础结构校验（业务规则：章节数 3-10，每章 1-8 页）
     *
     * @return true 表示结构合法
     */
    public boolean isStructurallyValid() {
        if (chapters.isEmpty() || chapters.size() < 3 || chapters.size() > 10) {
            return false;
        }
        for (GeneratedChapter chapter : chapters) {
            int pageCount = chapter.getPages().size();
            if (pageCount < 1 || pageCount > 8) {
                return false;
            }
            for (GeneratedPage page : chapter.getPages()) {
                if (page.getKeyPoints() == null
                        || page.getKeyPoints().isEmpty()
                        || page.getKeyPoints().size() > 6) {
                    return false;
                }
            }
        }
        return true;
    }

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public int getTargetPageCount() { return targetPageCount; }
    public void setTargetPageCount(int targetPageCount) { this.targetPageCount = targetPageCount; }

    public List<GeneratedChapter> getChapters() { return chapters; }
    public void setChapters(List<GeneratedChapter> chapters) { this.chapters = chapters; }
}

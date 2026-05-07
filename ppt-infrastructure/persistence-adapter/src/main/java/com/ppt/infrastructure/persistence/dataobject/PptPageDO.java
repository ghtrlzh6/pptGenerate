package com.ppt.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据对象（DO）：ppt_page 表
 * key_points 列使用 JSON 类型，由 JacksonTypeHandler 自动序列化/反序列化。
 */
@TableName(value = "ppt_page", autoResultMap = true)
public class PptPageDO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("page_id")
    private String pageId;

    @TableField("chapter_id")
    private String chapterId;

    @TableField("project_id")
    private String projectId;

    @TableField("page_order")
    private Integer pageOrder;

    @TableField("headline")
    private String headline;

    @TableField(value = "key_points", typeHandler = JacksonTypeHandler.class)
    private List<String> keyPoints;

    @TableField("speaker_notes")
    private String speakerNotes;

    @TableField("content_status")
    private String contentStatus;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;

    // ----------------------------------------------------------------
    // Getters & Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPageId() { return pageId; }
    public void setPageId(String pageId) { this.pageId = pageId; }

    public String getChapterId() { return chapterId; }
    public void setChapterId(String chapterId) { this.chapterId = chapterId; }

    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }

    public Integer getPageOrder() { return pageOrder; }
    public void setPageOrder(Integer pageOrder) { this.pageOrder = pageOrder; }

    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }

    public List<String> getKeyPoints() { return keyPoints; }
    public void setKeyPoints(List<String> keyPoints) { this.keyPoints = keyPoints; }

    public String getSpeakerNotes() { return speakerNotes; }
    public void setSpeakerNotes(String speakerNotes) { this.speakerNotes = speakerNotes; }

    public String getContentStatus() { return contentStatus; }
    public void setContentStatus(String contentStatus) { this.contentStatus = contentStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

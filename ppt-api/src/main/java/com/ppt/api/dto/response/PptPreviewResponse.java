package com.ppt.api.dto.response;

import java.util.List;

public class PptPreviewResponse {
    private String projectId;
    private String theme;
    private int slideCount;
    private int width;
    private int height;
    private List<SlideDto> slides;

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public int getSlideCount() {
        return slideCount;
    }

    public void setSlideCount(int slideCount) {
        this.slideCount = slideCount;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public List<SlideDto> getSlides() {
        return slides;
    }

    public void setSlides(List<SlideDto> slides) {
        this.slides = slides;
    }

    public static class SlideDto {
        private int pageNumber;
        private String imageUrl;

        public int getPageNumber() {
            return pageNumber;
        }

        public void setPageNumber(int pageNumber) {
            this.pageNumber = pageNumber;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }
    }
}

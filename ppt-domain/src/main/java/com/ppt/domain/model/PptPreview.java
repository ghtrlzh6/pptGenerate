package com.ppt.domain.model;

import java.util.List;

/**
 * Rendered PPT preview images for browser display.
 */
public class PptPreview {
    private final int slideCount;
    private final int width;
    private final int height;
    private final List<Slide> slides;

    public PptPreview(int slideCount, int width, int height, List<Slide> slides) {
        this.slideCount = slideCount;
        this.width = width;
        this.height = height;
        this.slides = slides;
    }

    public int getSlideCount() {
        return slideCount;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public List<Slide> getSlides() {
        return slides;
    }

    public static class Slide {
        private final int pageNumber;
        private final String contentType;
        private final String base64;

        public Slide(int pageNumber, String contentType, String base64) {
            this.pageNumber = pageNumber;
            this.contentType = contentType;
            this.base64 = base64;
        }

        public int getPageNumber() {
            return pageNumber;
        }

        public String getContentType() {
            return contentType;
        }

        public String getBase64() {
            return base64;
        }
    }
}

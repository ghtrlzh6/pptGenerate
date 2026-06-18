package com.ppt.domain.port;

import com.ppt.domain.model.PptPreview;

/**
 * Renders PPTX bytes into browser-friendly preview images.
 */
public interface PptPreviewRenderPort {

    PptPreview render(byte[] pptxBytes);
}

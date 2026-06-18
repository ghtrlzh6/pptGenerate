package com.ppt.infrastructure.generator;

import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.PptPreview;
import com.ppt.domain.port.PptPreviewRenderPort;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Component
public class PoiPptPreviewRenderAdapter implements PptPreviewRenderPort {

    private static final Logger log = LoggerFactory.getLogger(PoiPptPreviewRenderAdapter.class);
    private static final int PREVIEW_WIDTH = 960;
    private static final String CONTENT_TYPE = "image/png";

    @Override
    public PptPreview render(byte[] pptxBytes) {
        if (pptxBytes == null || pptxBytes.length == 0) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "PPTX content is empty");
        }

        try (XMLSlideShow ppt = new XMLSlideShow(new ByteArrayInputStream(pptxBytes))) {
            Dimension pageSize = ppt.getPageSize();
            double scale = PREVIEW_WIDTH / pageSize.getWidth();
            int width = PREVIEW_WIDTH;
            int height = (int) Math.round(pageSize.getHeight() * scale);

            List<PptPreview.Slide> previewSlides = new ArrayList<>();
            int pageNumber = 1;
            for (XSLFSlide slide : ppt.getSlides()) {
                BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
                Graphics2D graphics = image.createGraphics();
                try {
                    graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    graphics.setColor(Color.WHITE);
                    graphics.fillRect(0, 0, width, height);
                    graphics.scale(scale, scale);
                    slide.draw(graphics);
                } finally {
                    graphics.dispose();
                }

                previewSlides.add(new PptPreview.Slide(pageNumber, CONTENT_TYPE, encodePng(image)));
                pageNumber++;
            }
            return new PptPreview(previewSlides.size(), width, height, previewSlides);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Failed to render PPT preview", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "PPT preview rendering failed");
        }
    }

    private String encodePng(BufferedImage image) throws Exception {
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return Base64.getEncoder().encodeToString(output.toByteArray());
        }
    }
}

package com.ppt.infrastructure.generator;

import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.OutlineChapter;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.model.PptTheme;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.port.PageContentRepository;
import com.ppt.domain.port.PptGeneratorPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.sl.usermodel.TextParagraph;
import org.apache.poi.sl.usermodel.TextShape;
import org.apache.poi.sl.usermodel.VerticalAlignment;
import org.apache.poi.xslf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Apache POI 实现的 PPTX 生成器
 * <p>
 * 幻灯片结构：
 * 1. 封面页（项目标题 + 副标题）
 * 2. 每章节：章节标题分隔页 + N 个内容页（headline + keyPoints 列表）
 */
@Component
public class PptxGeneratorAdapter implements PptGeneratorPort {

    private static final Logger log = LoggerFactory.getLogger(PptxGeneratorAdapter.class);

    private final OutlineProjectRepository projectRepository;
    private final PageContentRepository pageContentRepository;
    private final UnsplashFetcher unsplashFetcher;

    public PptxGeneratorAdapter(OutlineProjectRepository projectRepository,
                                PageContentRepository pageContentRepository,
                                @Value("${app.image.unsplash.access-key:}") String unsplashAccessKey) {
        this.projectRepository = projectRepository;
        this.pageContentRepository = pageContentRepository;
        this.unsplashFetcher = new UnsplashFetcher(unsplashAccessKey);
    }

    @Override
    public byte[] generate(String projectId, PptTheme theme) {
        OutlineProject project = projectRepository.findByIdWithChapters(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        ThemeConfig cfg = ThemeConfig.of(theme);

        try (XMLSlideShow pptx = new XMLSlideShow();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // 设置幻灯片尺寸 16:9
            pptx.setPageSize(new Dimension(1280, 720));

            // 1. 封面页
            addCoverSlide(pptx, project, cfg);

            // 2. 章节内容
            List<OutlineChapter> chapters = project.getChapters();
            for (OutlineChapter chapter : chapters) {
                // 章节标题分隔页
                addChapterDividerSlide(pptx, chapter, cfg);
                // 每页内容
                for (OutlinePage page : chapter.getPages()) {
                    addContentSlide(pptx, page, cfg);
                }
            }

            pptx.write(out);
            log.info("PPTX generated for project={}, slides={}", projectId,
                    pptx.getSlides().size());
            return out.toByteArray();

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to generate PPTX for project={}", projectId, e);
            throw new RuntimeException("PPTX generation failed: " + e.getMessage(), e);
        }
    }

    // ----------------------------------------------------------------
    // 封面页
    // ----------------------------------------------------------------

    private void addCoverSlide(XMLSlideShow pptx, OutlineProject project, ThemeConfig cfg) {
        XSLFSlide slide = pptx.createSlide();
        fillBackground(slide, cfg.bgColor);

        // 主标题
        XSLFTextBox titleBox = slide.createTextBox();
        titleBox.setAnchor(new Rectangle(80, 200, 1120, 160));
        XSLFTextParagraph titlePara = titleBox.addNewTextParagraph();
        titlePara.setTextAlign(TextParagraph.TextAlign.CENTER);
        XSLFTextRun titleRun = titlePara.addNewTextRun();
        titleRun.setText(project.getTitle());
        titleRun.setFontSize(48.0);
        titleRun.setBold(true);
        titleRun.setFontColor(cfg.titleColor);
        titleRun.setFontFamily("微软雅黑");

        // 副标题（目标受众 / sourceText 前50字）
        String subtitle = buildSubtitle(project);
        XSLFTextBox subBox = slide.createTextBox();
        subBox.setAnchor(new Rectangle(80, 380, 1120, 80));
        XSLFTextParagraph subPara = subBox.getTextParagraphs().get(0);
        subPara.setTextAlign(TextParagraph.TextAlign.CENTER);
        XSLFTextRun subRun = subPara.addNewTextRun();
        subRun.setText(subtitle);
        subRun.setFontSize(22.0);
        subRun.setFontColor(cfg.subtitleColor);
        subRun.setFontFamily("微软雅黑");

        // 底部装饰线
        addDecorativeLine(slide, cfg.accentColor);
    }

    // ----------------------------------------------------------------
    // 章节分隔页
    // ----------------------------------------------------------------

    private void addChapterDividerSlide(XMLSlideShow pptx, OutlineChapter chapter, ThemeConfig cfg) {
        XSLFSlide slide = pptx.createSlide();
        fillBackground(slide, cfg.bgColor);

        // 全屏彩色背景块（用填色文本框模拟，比 slide background API 更可靠）
        XSLFTextBox bgBox = slide.createTextBox();
        bgBox.setAnchor(new Rectangle(0, 0, 1280, 720));
        fillTextBoxBackground(bgBox, cfg.accentColor);

        // 章节编号
        XSLFTextBox numBox = slide.createTextBox();
        numBox.setAnchor(new Rectangle(80, 270, 1120, 60));
        XSLFTextParagraph numPara = numBox.getTextParagraphs().get(0);
        numPara.setTextAlign(TextParagraph.TextAlign.CENTER);
        XSLFTextRun numRun = numPara.addNewTextRun();
        numRun.setText("Chapter " + chapter.getChapterOrder());
        numRun.setFontSize(20.0);
        numRun.setFontColor(cfg.bgColor);
        numRun.setFontFamily("微软雅黑");

        // 章节标题
        XSLFTextBox titleBox = slide.createTextBox();
        titleBox.setAnchor(new Rectangle(80, 320, 1120, 160));
        XSLFTextParagraph titlePara = titleBox.getTextParagraphs().get(0);
        titlePara.setTextAlign(TextParagraph.TextAlign.CENTER);
        XSLFTextRun titleRun = titlePara.addNewTextRun();
        titleRun.setText(chapter.getTitle());
        titleRun.setFontSize(40.0);
        titleRun.setBold(true);
        titleRun.setFontColor(cfg.bgColor);
        titleRun.setFontFamily("微软雅黑");
    }

    // ----------------------------------------------------------------
    // 内容页（三种布局循环使用）
    // ----------------------------------------------------------------

    private enum SlideLayout { CLASSIC, NUMBERED, TWO_COLUMN, IMAGE_LEFT, IMAGE_RIGHT }

    /** 5 种布局循环：图片布局仅在 3-6 条时参与轮换 */
    private SlideLayout selectLayout(int pageOrder, int keyPointCount) {
        if (keyPointCount <= 2) return SlideLayout.CLASSIC;
        if (keyPointCount >= 7) return SlideLayout.TWO_COLUMN;
        // 3-6 条时按页码在 5 种布局间循环
        SlideLayout[] cycle = {
            SlideLayout.CLASSIC,
            SlideLayout.NUMBERED,
            SlideLayout.IMAGE_LEFT,
            SlideLayout.TWO_COLUMN,
            SlideLayout.IMAGE_RIGHT
        };
        return cycle[(pageOrder - 1) % cycle.length];
    }

    private void addContentSlide(XMLSlideShow pptx, OutlinePage page, ThemeConfig cfg) {
        List<String> keyPoints = page.getKeyPoints();
        boolean hasContent = keyPoints != null && !keyPoints.isEmpty();
        String headline = page.getHeadline();
        boolean hasHeadline = headline != null && !headline.isBlank();

        // 无标题且无内容时跳过，避免产生空页
        if (!hasHeadline && !hasContent) {
            return;
        }

        // If page has been enriched, use enriched content with varied layouts
        if (page.getContentStatus() == OutlinePage.ContentStatus.ENRICHED) {
            pageContentRepository.findContentByPageId(page.getPageId()).ifPresentOrElse(
                enriched -> {
                    XSLFSlide enrichedSlide = pptx.createSlide();
                    fillBackground(enrichedSlide, cfg.bgColor);
                    addSlideHeaderBar(enrichedSlide, hasHeadline ? headline : "", cfg);

                    boolean hasKP = enriched.getKeyPointsEnriched() != null
                            && !enriched.getKeyPointsEnriched().isEmpty();
                    boolean hasCit = enriched.getCitations() != null
                            && !enriched.getCitations().isEmpty();

                    // Mirror the non-enriched 5-layout cycle so image layouts appear at the
                    // same page positions as IMAGE_LEFT / IMAGE_RIGHT in non-enriched slides:
                    //   CLASSIC→E0, NUMBERED→E1, IMAGE_LEFT→E4, TWO_COLUMN→E2, IMAGE_RIGHT→E5
                    int[] enrichedCycle = {0, 1, 4, 2, 5};
                    int layoutIdx = enrichedCycle[(page.getPageOrder() - 1) % enrichedCycle.length];
                    // Each layout handles absent keyPoints/citations gracefully (internal fallbacks).

                    switch (layoutIdx) {
                        case 1  -> addEnrichedKeyPointsLayout(enrichedSlide, enriched, cfg);
                        case 2  -> addEnrichedSplitLayout(enrichedSlide, enriched, cfg);
                        case 3  -> addEnrichedCitationsLayout(enrichedSlide, enriched, cfg);
                        case 4  -> addEnrichedImageLayout(pptx, enrichedSlide, headline, enriched, cfg, true);
                        case 5  -> addEnrichedImageLayout(pptx, enrichedSlide, headline, enriched, cfg, false);
                        default -> addEnrichedTextLayout(enrichedSlide, enriched.getEnrichedText(), cfg);
                    }
                },
                // No enriched content stored — fall through to keyPoints render below
                () -> {
                    XSLFSlide slide = pptx.createSlide();
                    fillBackground(slide, cfg.bgColor);
                    addSlideHeaderBar(slide, hasHeadline ? headline : "", cfg);
                    if (keyPoints != null && !keyPoints.isEmpty()) {
                        addClassicLayout(slide, keyPoints, cfg);
                    }
                }
            );
            return;
        }

        XSLFSlide slide = pptx.createSlide();
        fillBackground(slide, cfg.bgColor);

        // 顶部彩色标题条
        addSlideHeaderBar(slide, hasHeadline ? headline : "", cfg);

        // 根据内容条数和页码选择布局
        if (hasContent) {
            SlideLayout layout = selectLayout(page.getPageOrder(), keyPoints.size());
            switch (layout) {
                case NUMBERED    -> addNumberedLayout(slide, keyPoints, cfg);
                case TWO_COLUMN  -> addTwoColumnLayout(slide, keyPoints, cfg);
                case IMAGE_LEFT  -> addImageLayout(pptx, slide, headline, keyPoints, cfg, true);
                case IMAGE_RIGHT -> addImageLayout(pptx, slide, headline, keyPoints, cfg, false);
                default          -> addClassicLayout(slide, keyPoints, cfg);
            }
        }
    }

    /** 提取顶部标题条，供各布局复用 */
    private void addSlideHeaderBar(XSLFSlide slide, String headline, ThemeConfig cfg) {
        XSLFTextBox headerBar = slide.createTextBox();
        headerBar.setAnchor(new Rectangle(0, 0, 1280, 90));
        fillTextBoxBackground(headerBar, cfg.accentColor);
        headerBar.setVerticalAlignment(VerticalAlignment.MIDDLE);
        XSLFTextParagraph para = headerBar.getTextParagraphs().get(0);
        para.setTextAlign(TextParagraph.TextAlign.LEFT);
        para.setIndent(50.0);
        XSLFTextRun run = para.addNewTextRun();
        run.setText(headline);
        run.setFontSize(28.0);
        run.setBold(true);
        run.setFontColor(cfg.bgColor);
        run.setFontFamily("微软雅黑");
    }

    /**
     * 布局 E0（enriched plain）：渲染 RAG 浓缩文本（段落形式）
     */
    private void addEnrichedTextLayout(XSLFSlide slide, String enrichedText, ThemeConfig cfg) {
        if (enrichedText == null || enrichedText.isBlank()) return;
        XSLFTextBox textBox = slide.createTextBox();
        textBox.setAnchor(new Rectangle(60, 105, 1160, 590));
        textBox.setVerticalAlignment(VerticalAlignment.TOP);
        textBox.setTextAutofit(TextShape.TextAutofit.NORMAL);
        XSLFTextParagraph para = textBox.getTextParagraphs().get(0);
        para.setLineSpacing(148.0);
        XSLFTextRun run = para.addNewTextRun();
        String text = enrichedText.length() > 600 ? enrichedText.substring(0, 600) + "\u2026" : enrichedText;
        run.setText(text);
        run.setFontSize(16.0);
        run.setFontColor(cfg.bodyColor);
        run.setFontFamily("微软雅黑");
    }

    /**
     * 布局 E1（enriched key points）：展示增强要点（原始 + 扩展）
     * 左侧彩色序号块，右侧加粗标题 + 浅色扩展说明
     */
    private void addEnrichedKeyPointsLayout(XSLFSlide slide,
            com.ppt.domain.model.EnrichedContent enriched, ThemeConfig cfg) {
        var kps = enriched.getKeyPointsEnriched();
        if (kps == null || kps.isEmpty()) {
            addEnrichedTextLayout(slide, enriched.getEnrichedText(), cfg);
            return;
        }
        int count = Math.min(kps.size(), 5);
        double contentH = 580.0;
        double itemH = contentH / count;

        for (int i = 0; i < count; i++) {
            var kp = kps.get(i);
            double itemY = 110 + i * itemH;
            double numBoxH = Math.min(itemH * 0.55, 58.0);
            double numBoxY = itemY + (itemH - numBoxH) / 2.0;

            // Colored index box
            XSLFTextBox numBox = slide.createTextBox();
            numBox.setAnchor(new Rectangle(60, (int) numBoxY, 56, (int) numBoxH));
            fillTextBoxBackground(numBox, cfg.accentColor);
            numBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph numPara = numBox.getTextParagraphs().get(0);
            numPara.setTextAlign(TextParagraph.TextAlign.CENTER);
            XSLFTextRun numRun = numPara.addNewTextRun();
            numRun.setText(String.format("%02d", i + 1));
            numRun.setFontSize(Math.min(20.0, itemH * 0.38));
            numRun.setBold(true);
            numRun.setFontColor(cfg.bgColor);
            numRun.setFontFamily("微软雅黑");

            // Original (bold)
            XSLFTextBox origBox = slide.createTextBox();
            origBox.setAnchor(new Rectangle(130, (int) itemY, 1110, (int)(itemH * 0.42)));
            origBox.setVerticalAlignment(VerticalAlignment.BOTTOM);
            XSLFTextParagraph origPara = origBox.getTextParagraphs().get(0);
            XSLFTextRun origRun = origPara.addNewTextRun();
            origRun.setText(kp.getOriginal() != null ? kp.getOriginal() : "");
            origRun.setFontSize(Math.min(18.0, itemH * 0.32));
            origRun.setBold(true);
            origRun.setFontColor(cfg.bodyColor);
            origRun.setFontFamily("微软雅黑");

            // Expanded (lighter)
            if (kp.getExpanded() != null && !kp.getExpanded().isBlank()) {
                XSLFTextBox expBox = slide.createTextBox();
                expBox.setAnchor(new Rectangle(130, (int)(itemY + itemH * 0.42), 1110, (int)(itemH * 0.52)));
                expBox.setVerticalAlignment(VerticalAlignment.TOP);
                XSLFTextParagraph expPara = expBox.getTextParagraphs().get(0);
                expPara.setLineSpacing(120.0);
                XSLFTextRun expRun = expPara.addNewTextRun();
                String expanded = kp.getExpanded();
                expRun.setText(expanded.length() > 80 ? expanded.substring(0, 80) + "…" : expanded);
                expRun.setFontSize(Math.max(13.0, Math.min(15.0, itemH * 0.26)));
                expRun.setFontColor(cfg.subtitleColor);
                expRun.setFontFamily("微软雅黑");
            }
        }
    }

    /**
     * 布局 E2（enriched split）：左栏 enrichedText，右栏增强要点列表
     */
    private void addEnrichedSplitLayout(XSLFSlide slide,
            com.ppt.domain.model.EnrichedContent enriched, ThemeConfig cfg) {
        // Left: enriched text block (55% width)
        String text = enriched.getEnrichedText();
        if (text != null && !text.isBlank()) {
            XSLFTextBox leftBox = slide.createTextBox();
            leftBox.setAnchor(new Rectangle(60, 105, 670, 590));
            leftBox.setVerticalAlignment(VerticalAlignment.TOP);
            leftBox.setTextAutofit(TextShape.TextAutofit.NORMAL);
            XSLFTextParagraph para = leftBox.getTextParagraphs().get(0);
            para.setLineSpacing(148.0);
            XSLFTextRun run = para.addNewTextRun();
            String leftText = text.length() > 350 ? text.substring(0, 350) + "\u2026" : text;
            run.setText(leftText);
            run.setFontSize(15.0);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }

        // Vertical divider
        XSLFTextBox divider = slide.createTextBox();
        divider.setAnchor(new Rectangle(748, 120, 3, 560));
        fillTextBoxBackground(divider, cfg.accentColor);

        // Right: key points list (use original text)
        var kps = enriched.getKeyPointsEnriched();
        if (kps != null && !kps.isEmpty()) {
            int count = Math.min(kps.size(), 6);
            double itemH = 580.0 / count;
            for (int i = 0; i < count; i++) {
                double itemY = 110 + i * itemH;
                XSLFTextBox kpBox = slide.createTextBox();
                kpBox.setAnchor(new Rectangle(762, (int) itemY, 468, (int) itemH));
                kpBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
                XSLFTextParagraph para = kpBox.getTextParagraphs().get(0);
                para.setLineSpacing(125.0);
                XSLFTextRun run = para.addNewTextRun();
                run.setText("▸  " + (kps.get(i).getOriginal() != null ? kps.get(i).getOriginal() : ""));
                run.setFontSize(Math.max(14.0, Math.min(18.0, itemH * 0.4)));
                run.setFontColor(cfg.bodyColor);
                run.setFontFamily("微软雅黑");
            }
        }
    }

    /**
     * 布局 E3（enriched + citations）：上方正文，下方引用来源面板
     */
    private void addEnrichedCitationsLayout(XSLFSlide slide,
            com.ppt.domain.model.EnrichedContent enriched, ThemeConfig cfg) {
        var citations = enriched.getCitations();
        boolean hasCit = citations != null && !citations.isEmpty();

        // Main text (70% height when citations present, full when not)
        String text = enriched.getEnrichedText();
        int textH = hasCit ? 370 : 590;
        if (text != null && !text.isBlank()) {
            XSLFTextBox textBox = slide.createTextBox();
            textBox.setAnchor(new Rectangle(60, 105, 1160, textH));
            textBox.setVerticalAlignment(VerticalAlignment.TOP);
            textBox.setTextAutofit(TextShape.TextAutofit.NORMAL);
            XSLFTextParagraph para = textBox.getTextParagraphs().get(0);
            para.setLineSpacing(148.0);
            XSLFTextRun run = para.addNewTextRun();
            int maxLen = hasCit ? 300 : 600;
            String citText = text.length() > maxLen ? text.substring(0, maxLen) + "\u2026" : text;
            run.setText(citText);
            run.setFontSize(16.0);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }

        if (!hasCit) return;

        // Citations panel background
        int panelY = 500;
        XSLFTextBox panelBg = slide.createTextBox();
        panelBg.setAnchor(new Rectangle(0, panelY, 1280, 220));
        fillTextBoxBackground(panelBg, new Color(cfg.accentColor.getRed(),
                cfg.accentColor.getGreen(), cfg.accentColor.getBlue(), 30));

        // "参考来源" label
        XSLFTextBox labelBox = slide.createTextBox();
        labelBox.setAnchor(new Rectangle(60, panelY + 10, 200, 30));
        XSLFTextParagraph lp = labelBox.getTextParagraphs().get(0);
        XSLFTextRun lr = lp.addNewTextRun();
        lr.setText("参考来源");
        lr.setFontSize(13.0);
        lr.setBold(true);
        lr.setFontColor(cfg.accentColor);
        lr.setFontFamily("微软雅黑");

        // Each citation as a chip row
        int citCount = Math.min(citations.size(), 4);
        int chipW = (1160) / Math.max(citCount, 1);
        for (int i = 0; i < citCount; i++) {
            var cit = citations.get(i);
            XSLFTextBox chip = slide.createTextBox();
            chip.setAnchor(new Rectangle(60 + i * chipW, panelY + 48, chipW - 12, 48));
            fillTextBoxBackground(chip, cfg.accentColor);
            chip.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph cp = chip.getTextParagraphs().get(0);
            cp.setTextAlign(TextParagraph.TextAlign.LEFT);
            cp.setIndent(8.0);
            XSLFTextRun cr = cp.addNewTextRun();
            String src = cit.getSource() != null ? cit.getSource() : "来源 " + (i + 1);
            if (src.length() > 28) src = src.substring(0, 28) + "…";
            cr.setText("[" + (i + 1) + "] " + src);
            cr.setFontSize(12.0);
            cr.setFontColor(cfg.bgColor);
            cr.setFontFamily("微软雅黑");

            // Relevance indicator
            if (cit.getRelevance() != null) {
                XSLFTextBox rel = slide.createTextBox();
                rel.setAnchor(new Rectangle(60 + i * chipW, panelY + 100, chipW - 12, 22));
                XSLFTextParagraph rp = rel.getTextParagraphs().get(0);
                rp.setIndent(8.0);
                XSLFTextRun rr = rp.addNewTextRun();
                rr.setText("相关度: " + cit.getRelevance());
                rr.setFontSize(11.0);
                rr.setFontColor(cfg.subtitleColor);
                rr.setFontFamily("微软雅黑");
            }
        }
    }

    /**
     * 布局 E5/E6（enriched + image）：图片 + 浓缩文本并排
     * imageOnLeft=true 时图片在左560px，文字在右；反之图片在右。
     * 若图片获取失败，降级到 E2（split）布局。
     */
    private void addEnrichedImageLayout(XMLSlideShow pptx, XSLFSlide slide,
            String headline, com.ppt.domain.model.EnrichedContent enriched,
            ThemeConfig cfg, boolean imageOnLeft) {
        int imgX  = imageOnLeft ? 0   : 720;
        int textX = imageOnLeft ? 590 : 20;
        int colW  = 670;

        // Try Unsplash first; if unavailable, use a decorative color panel
        boolean imageAdded = false;
        byte[] imgBytes = unsplashFetcher.fetchImage(headline != null ? headline : "abstract");
        if (imgBytes != null && imgBytes.length > 0) {
            try {
                XSLFPictureData picData = pptx.addPicture(imgBytes, XSLFPictureData.PictureType.JPEG);
                XSLFPictureShape pic = slide.createPicture(picData);
                pic.setAnchor(new Rectangle(imgX, 90, 560, 630));
                imageAdded = true;
            } catch (Exception e) {
                log.warn("Failed to embed Unsplash image, using decorative panel", e);
            }
        }
        if (!imageAdded) {
            addDecorativeSidebar(slide, imgX, 90, 560, 630, headline, cfg);
        }

        // Enriched text in the text column (top ~55%)
        String text = enriched.getEnrichedText();
        if (text != null && !text.isBlank()) {
            XSLFTextBox textBox = slide.createTextBox();
            textBox.setAnchor(new Rectangle(textX, 105, colW, 360));
            textBox.setVerticalAlignment(VerticalAlignment.TOP);
            textBox.setTextAutofit(TextShape.TextAutofit.NORMAL);
            XSLFTextParagraph para = textBox.getTextParagraphs().get(0);
            para.setLineSpacing(148.0);
            XSLFTextRun run = para.addNewTextRun();
            String imgText = text.length() > 280 ? text.substring(0, 280) + "\u2026" : text;
            run.setText(imgText);
            run.setFontSize(15.0);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }

        // Key points in the lower portion (bottom ~30%)
        var kps = enriched.getKeyPointsEnriched();
        if (kps != null && !kps.isEmpty()) {
            int count = Math.min(kps.size(), 3);
            double itemH = 180.0 / count;
            for (int i = 0; i < count; i++) {
                double itemY = 500 + i * itemH;

                // Small accent dot
                XSLFTextBox dot = slide.createTextBox();
                dot.setAnchor(new Rectangle(textX, (int)(itemY + itemH * 0.35), 5, (int)(itemH * 0.3)));
                fillTextBoxBackground(dot, cfg.accentColor);

                XSLFTextBox kpBox = slide.createTextBox();
                kpBox.setAnchor(new Rectangle(textX + 14, (int) itemY, colW - 14, (int) itemH));
                kpBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
                XSLFTextParagraph para = kpBox.getTextParagraphs().get(0);
                para.setLineSpacing(120.0);
                XSLFTextRun run = para.addNewTextRun();
                run.setText(kps.get(i).getOriginal() != null ? kps.get(i).getOriginal() : "");
                run.setFontSize(14.0);
                run.setFontColor(cfg.bodyColor);
                run.setFontFamily("微软雅黑");
            }
        }
    }

    /**
     * 装饰性侧边栏：当图片获取失败时用于替代真实图片。
     * 渲染一个带设计感的色块面板（主题强调色背景 + 分隔线 + 标题文字）。
     */
    private void addDecorativeSidebar(XSLFSlide slide, int x, int y, int w, int h,
                                       String title, ThemeConfig cfg) {
        // Main panel background (accent color)
        XSLFTextBox bg = slide.createTextBox();
        bg.setAnchor(new Rectangle(x, y, w, h));
        fillTextBoxBackground(bg, cfg.accentColor);

        // Top dark strip
        Color dark = cfg.accentColor.darker();
        XSLFTextBox topStrip = slide.createTextBox();
        topStrip.setAnchor(new Rectangle(x, y, w, 10));
        fillTextBoxBackground(topStrip, dark);

        // Bottom dark strip
        XSLFTextBox botStrip = slide.createTextBox();
        botStrip.setAnchor(new Rectangle(x, y + h - 10, w, 10));
        fillTextBoxBackground(botStrip, dark);

        // Three decorative horizontal bars (design motif)
        int barW = (int)(w * 0.55), barH = 5, barX = x + (w - barW) / 2;
        int barStartY = y + h / 2 - 30;
        for (int i = 0; i < 3; i++) {
            XSLFTextBox bar = slide.createTextBox();
            bar.setAnchor(new Rectangle(barX, barStartY + i * 18, barW - i * 40, barH));
            fillTextBoxBackground(bar, cfg.bgColor);
        }

        // Section title text in lower portion
        if (title != null && !title.isBlank()) {
            String label = title.length() > 28 ? title.substring(0, 28) + "\u2026" : title;
            XSLFTextBox tb = slide.createTextBox();
            tb.setAnchor(new Rectangle(x + 24, y + h / 2 + 50, w - 48, 120));
            tb.setVerticalAlignment(VerticalAlignment.TOP);
            tb.setTextAutofit(TextShape.TextAutofit.NORMAL);
            XSLFTextParagraph tp = tb.getTextParagraphs().get(0);
            tp.setTextAlign(TextParagraph.TextAlign.CENTER);
            tp.setLineSpacing(130.0);
            XSLFTextRun tr = tp.addNewTextRun();
            tr.setText(label);
            tr.setFontSize(22.0);
            tr.setBold(true);
            tr.setFontColor(cfg.bgColor);
            tr.setFontFamily("微软雅黑");
        }
    }

    /**
     * 布局 A：经典项目符号列表
     * 每条独立文本框精确 Y 定位，确保内容均匀填满全页，不堆在顶部
     */
    private void addClassicLayout(XSLFSlide slide, List<String> keyPoints, ThemeConfig cfg) {
        int count = keyPoints.size();
        // 内容区：标题条底部 100 → 页面底部 700（留 20pt 底边距）
        double startY = 100.0;
        double contentH = 600.0;
        double itemH = contentH / count;
        double fontSize = Math.max(16.0, Math.min(24.0, itemH * 0.42));

        for (int i = 0; i < count; i++) {
            double itemY = startY + i * itemH;

            // 左侧装饰色块（细条，起视觉引导作用）
            XSLFTextBox accent = slide.createTextBox();
            accent.setAnchor(new Rectangle(60, (int)(itemY + itemH * 0.25), 6, (int)(itemH * 0.5)));
            fillTextBoxBackground(accent, cfg.accentColor);

            // 内容文字
            XSLFTextBox textBox = slide.createTextBox();
            textBox.setAnchor(new Rectangle(80, (int) itemY, 1160, (int) itemH));
            textBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph para = textBox.getTextParagraphs().get(0);
            para.setLineSpacing(130.0);
            XSLFTextRun run = para.addNewTextRun();
            run.setText("▸  " + keyPoints.get(i));
            run.setFontSize(fontSize);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }
    }

    /**
     * 布局 B：编号块（左侧彩色序号 + 右侧文字）
     * 适合 3-6 条，视觉层次感强
     */
    private void addNumberedLayout(XSLFSlide slide, List<String> keyPoints, ThemeConfig cfg) {
        int count = keyPoints.size();
        double contentH = 580.0;
        double itemH = contentH / count;
        double numFontSize = Math.min(26.0, itemH * 0.45);
        double textFontSize = Math.max(16.0, Math.min(22.0, itemH * 0.38));
        double numBoxH = Math.min(itemH * 0.65, 70.0);
        double numBoxW = 80.0;

        for (int i = 0; i < count; i++) {
            double itemY = 100 + i * itemH;
            double numBoxY = itemY + (itemH - numBoxH) / 2.0;

            // 左侧彩色编号框
            XSLFTextBox numBox = slide.createTextBox();
            numBox.setAnchor(new Rectangle((int) 60, (int) numBoxY, (int) numBoxW, (int) numBoxH));
            fillTextBoxBackground(numBox, cfg.accentColor);
            numBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph numPara = numBox.getTextParagraphs().get(0);
            numPara.setTextAlign(TextParagraph.TextAlign.CENTER);
            XSLFTextRun numRun = numPara.addNewTextRun();
            numRun.setText(String.format("%02d", i + 1));
            numRun.setFontSize(numFontSize);
            numRun.setBold(true);
            numRun.setFontColor(cfg.bgColor);
            numRun.setFontFamily("微软雅黑");

            // 右侧文字
            XSLFTextBox textBox = slide.createTextBox();
            textBox.setAnchor(new Rectangle(160, (int) itemY, 1080, (int) itemH));
            textBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph textPara = textBox.getTextParagraphs().get(0);
            textPara.setLineSpacing(130.0);
            XSLFTextRun textRun = textPara.addNewTextRun();
            textRun.setText(keyPoints.get(i));
            textRun.setFontSize(textFontSize);
            textRun.setFontColor(cfg.bodyColor);
            textRun.setFontFamily("微软雅黑");
        }
    }

    /**
     * 布局 C：双列（左右各一列，每条独立文本框精确 Y 定位）
     * 适合 7 条及以上，节省纵向空间
     */
    private void addTwoColumnLayout(XSLFSlide slide, List<String> keyPoints, ThemeConfig cfg) {
        int count = keyPoints.size();
        int leftCount = (count + 1) / 2;   // ceil(count/2)
        int rightCount = count - leftCount;

        double startY = 100.0;
        double contentH = 600.0;
        // 按较多的那一列计算行高
        double itemH = contentH / leftCount;
        double fontSize = Math.max(15.0, Math.min(20.0, itemH * 0.42));

        // 中间分隔线
        XSLFTextBox divider = slide.createTextBox();
        divider.setAnchor(new Rectangle(643, 110, 4, 580));
        fillTextBoxBackground(divider, cfg.accentColor);

        // 左列：每条独立文本框
        for (int i = 0; i < leftCount; i++) {
            double itemY = startY + i * itemH;
            XSLFTextBox box = slide.createTextBox();
            box.setAnchor(new Rectangle(60, (int) itemY, 570, (int) itemH));
            box.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph para = box.getTextParagraphs().get(0);
            para.setLineSpacing(130.0);
            XSLFTextRun run = para.addNewTextRun();
            run.setText("▸  " + keyPoints.get(i));
            run.setFontSize(fontSize);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }

        // 右列：每条独立文本框（行高与左列一致保持对齐）
        for (int i = 0; i < rightCount; i++) {
            double itemY = startY + i * itemH;
            XSLFTextBox box = slide.createTextBox();
            box.setAnchor(new Rectangle(660, (int) itemY, 570, (int) itemH));
            box.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph para = box.getTextParagraphs().get(0);
            para.setLineSpacing(130.0);
            XSLFTextRun run = para.addNewTextRun();
            run.setText("▸  " + keyPoints.get(leftCount + i));
            run.setFontSize(fontSize);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }
    }

    // 以下旧方法已被上面替换，保留编译占位避免引用报错
    @SuppressWarnings("unused")
    private void fillColumnBullets_unused(XSLFTextBox box, List<String> points,
                                   double fontSize, double areaH, ThemeConfig cfg) {
        int count = points.size();
        for (int i = 0; i < count; i++) {
            XSLFTextParagraph para = (i == 0)
                    ? box.getTextParagraphs().get(0)
                    : box.addNewTextParagraph();
            para.setBullet(true);
            para.setBulletCharacter("▸");
            para.setIndent(16.0);
            para.setLineSpacing(130.0);
            XSLFTextRun run = para.addNewTextRun();
            run.setText(points.get(i));
            run.setFontSize(fontSize);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }
    }

    // ----------------------------------------------------------------
    // 布局 D/E：图文并排
    // ----------------------------------------------------------------

    /**
     * imageOnLeft=true 时图片在左 560px，文字在右；反之图片在右。
     * Unsplash 图片获取失败时自动降级为 CLASSIC 布局。
     */
    private void addImageLayout(XMLSlideShow pptx, XSLFSlide slide,
                                String headline, List<String> keyPoints,
                                ThemeConfig cfg, boolean imageOnLeft) {
        byte[] imgBytes = unsplashFetcher.fetchImage(headline != null ? headline : "abstract");
        if (imgBytes == null || imgBytes.length == 0) {
            addClassicLayout(slide, keyPoints, cfg);
            return;
        }

        int imgX  = imageOnLeft ? 0   : 720;
        int textX = imageOnLeft ? 590 : 20;
        int colW  = 670;

        // 嵌入图片
        try {
            XSLFPictureData picData = pptx.addPicture(imgBytes, XSLFPictureData.PictureType.JPEG);
            XSLFPictureShape pic = slide.createPicture(picData);
            pic.setAnchor(new Rectangle(imgX, 90, 560, 630));
        } catch (Exception e) {
            log.warn("Failed to embed Unsplash image, fallback to classic layout", e);
            addClassicLayout(slide, keyPoints, cfg);
            return;
        }

        // 文字区域：每条独立定位，垂直均匀分布
        int count = keyPoints.size();
        double startY  = 100.0;
        double contentH = 600.0;
        double itemH   = contentH / count;
        double fontSize = Math.max(15.0, Math.min(22.0, itemH * 0.40));

        for (int i = 0; i < count; i++) {
            double itemY = startY + i * itemH;

            XSLFTextBox accent = slide.createTextBox();
            accent.setAnchor(new Rectangle(textX, (int)(itemY + itemH * 0.25), 5, (int)(itemH * 0.5)));
            fillTextBoxBackground(accent, cfg.accentColor);

            XSLFTextBox textBox = slide.createTextBox();
            textBox.setAnchor(new Rectangle(textX + 14, (int) itemY, colW - 14, (int) itemH));
            textBox.setVerticalAlignment(VerticalAlignment.MIDDLE);
            XSLFTextParagraph para = textBox.getTextParagraphs().get(0);
            para.setLineSpacing(130.0);
            XSLFTextRun run = para.addNewTextRun();
            run.setText("▸  " + keyPoints.get(i));
            run.setFontSize(fontSize);
            run.setFontColor(cfg.bodyColor);
            run.setFontFamily("微软雅黑");
        }
    }

    // ----------------------------------------------------------------
    // 工具方法
    // ----------------------------------------------------------------

    private void fillBackground(XSLFSlide slide, Color color) {
        XSLFBackground bg = slide.getBackground();
        bg.setFillColor(color);
    }

    private void fillTextBoxBackground(XSLFTextBox box, Color color) {
        box.setFillColor(color);
    }

    private void addDecorativeLine(XSLFSlide slide, Color color) {
        XSLFTextBox line = slide.createTextBox();
        line.setAnchor(new Rectangle(80, 490, 1120, 4));
        line.setFillColor(color);
    }

    private String buildSubtitle(OutlineProject project) {
        if (project.getTargetAudience() != null && !project.getTargetAudience().isBlank()) {
            return "受众：" + project.getTargetAudience();
        }
        String src = project.getSourceText();
        if (src != null && src.length() > 50) {
            return src.substring(0, 50) + "…";
        }
        return src != null ? src : "";
    }

    // ----------------------------------------------------------------
    // 主题配色
    // ----------------------------------------------------------------

    private static class ThemeConfig {
        Color bgColor;
        Color accentColor;
        Color titleColor;
        Color subtitleColor;
        Color bodyColor;

        static ThemeConfig of(PptTheme theme) {
            ThemeConfig c = new ThemeConfig();
            switch (theme) {
                case BLUE_BUSINESS -> {
                    c.bgColor = Color.WHITE;
                    c.accentColor = new Color(0x1565C0);   // 深蓝
                    c.titleColor = new Color(0x1565C0);
                    c.subtitleColor = new Color(0x555555);
                    c.bodyColor = new Color(0x222222);
                }
                case WHITE_MINIMAL -> {
                    c.bgColor = new Color(0xFAFAFA);
                    c.accentColor = new Color(0x424242);   // 深灰
                    c.titleColor = new Color(0x212121);
                    c.subtitleColor = new Color(0x757575);
                    c.bodyColor = new Color(0x333333);
                }
                case DARK_TECH -> {
                    c.bgColor = new Color(0x1A1A2E);       // 深蓝黑
                    c.accentColor = new Color(0x00BCD4);   // 青色
                    c.titleColor = new Color(0xE0E0E0);
                    c.subtitleColor = new Color(0x90CAF9);
                    c.bodyColor = new Color(0xCFD8DC);
                }
                default -> {
                    c.bgColor = Color.WHITE;
                    c.accentColor = new Color(0x1565C0);
                    c.titleColor = new Color(0x1565C0);
                    c.subtitleColor = new Color(0x555555);
                    c.bodyColor = new Color(0x222222);
                }
            }
            return c;
        }
    }

    // ----------------------------------------------------------------
    // Unsplash 图片获取
    // ----------------------------------------------------------------

    /**
     * 调用 Unsplash Search API 获取与关键词匹配的横向图片，并下载原始字节。
     * 结果按关键词缓存，避免同一 PPT 中重复请求。
     * 任何网络 / 解析异常均静默处理，返回 null（调用方负责降级）。
     */
    static class UnsplashFetcher {

        private static final String API_BASE = "https://api.unsplash.com";
        private final String accessKey;
        private final HttpClient http;
        private final ObjectMapper mapper = new ObjectMapper();
        /** 本次生成会话内缓存图片字节，key = 搜索词 */
        private final Map<String, byte[]> cache = new ConcurrentHashMap<>();

        UnsplashFetcher(String accessKey) {
            this.accessKey = accessKey;
            this.http = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(8))
                    .build();
        }

        /**
         * 用 query 搜索一张横向照片，返回 JPEG 字节；失败返回 null。
         */
        byte[] fetchImage(String query) {
            return cache.computeIfAbsent(query, this::doFetch);
        }

        private byte[] doFetch(String query) {
            try {
                String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
                String searchUrl = API_BASE + "/search/photos?query=" + encoded
                        + "&per_page=1&orientation=landscape";

                HttpRequest searchReq = HttpRequest.newBuilder()
                        .uri(URI.create(searchUrl))
                        .header("Authorization", "Client-ID " + accessKey)
                        .header("Accept-Version", "v1")
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

                HttpResponse<String> searchResp =
                        http.send(searchReq, HttpResponse.BodyHandlers.ofString());

                if (searchResp.statusCode() != 200) {
                    log.warn("Unsplash search returned HTTP {}", searchResp.statusCode());
                    return null;
                }

                // 解析 results[0].urls.small
                JsonNode root = mapper.readTree(searchResp.body());
                JsonNode results = root.path("results");
                if (!results.isArray() || results.isEmpty()) {
                    log.warn("Unsplash: no results for query={}", query);
                    return null;
                }
                String imgUrl = results.get(0).path("urls").path("small").asText(null);
                if (imgUrl == null || imgUrl.isBlank()) {
                    return null;
                }

                // 下载图片
                HttpRequest imgReq = HttpRequest.newBuilder()
                        .uri(URI.create(imgUrl))
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();
                HttpResponse<InputStream> imgResp =
                        http.send(imgReq, HttpResponse.BodyHandlers.ofInputStream());
                if (imgResp.statusCode() != 200) {
                    log.warn("Unsplash image download returned HTTP {}", imgResp.statusCode());
                    return null;
                }
                byte[] bytes = imgResp.body().readAllBytes();
                log.info("Unsplash image fetched for query='{}', size={}B", query, bytes.length);
                return bytes;

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("Unsplash fetch interrupted for query={}", query);
                return null;
            } catch (Exception e) {
                log.warn("Unsplash fetch failed for query={}: {}", query, e.getMessage());
                return null;
            }
        }
    }
}

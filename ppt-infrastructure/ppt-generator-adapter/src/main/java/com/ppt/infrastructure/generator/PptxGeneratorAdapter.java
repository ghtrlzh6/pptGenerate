package com.ppt.infrastructure.generator;

import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.OutlineChapter;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.model.PptTheme;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.port.PptGeneratorPort;
import org.apache.poi.sl.usermodel.TextParagraph;
import org.apache.poi.sl.usermodel.VerticalAlignment;
import org.apache.poi.xslf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.util.List;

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

    public PptxGeneratorAdapter(OutlineProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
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

    private enum SlideLayout { CLASSIC, NUMBERED, TWO_COLUMN }

    private SlideLayout selectLayout(int pageOrder, int keyPointCount) {
        if (keyPointCount <= 2) return SlideLayout.CLASSIC;
        if (keyPointCount >= 7) return SlideLayout.TWO_COLUMN;
        // 3-6 条时按页码循环：0=CLASSIC, 1=NUMBERED, 2=TWO_COLUMN
        return SlideLayout.values()[(pageOrder - 1) % 3];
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

        XSLFSlide slide = pptx.createSlide();
        fillBackground(slide, cfg.bgColor);

        // 顶部彩色标题条
        addSlideHeaderBar(slide, hasHeadline ? headline : "", cfg);

        // 根据内容条数和页码选择布局
        if (hasContent) {
            SlideLayout layout = selectLayout(page.getPageOrder(), keyPoints.size());
            switch (layout) {
                case NUMBERED   -> addNumberedLayout(slide, keyPoints, cfg);
                case TWO_COLUMN -> addTwoColumnLayout(slide, keyPoints, cfg);
                default         -> addClassicLayout(slide, keyPoints, cfg);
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
     * 布局 A：经典项目符号列表（全宽，均匀间距）
     * 适合 1-2 条或任意条数的兜底布局
     */
    private void addClassicLayout(XSLFSlide slide, List<String> keyPoints, ThemeConfig cfg) {
        int count = keyPoints.size();
        double contentH = 580.0;
        double fontSize = Math.max(16.0, Math.min(24.0, contentH / count / 3.5));
        double lineH = fontSize * 1.35;
        double spaceBefore = Math.max(10.0, (contentH - count * lineH) / (count + 1));

        XSLFTextBox box = slide.createTextBox();
        box.setAnchor(new Rectangle(60, 100, 1160, 580));

        for (int i = 0; i < count; i++) {
            XSLFTextParagraph para = (i == 0)
                    ? box.getTextParagraphs().get(0)
                    : box.addNewTextParagraph();
            para.setBullet(true);
            para.setBulletCharacter("▸");
            para.setIndent(20.0);
            para.setSpaceBefore(spaceBefore);
            para.setLineSpacing(130.0);
            XSLFTextRun run = para.addNewTextRun();
            run.setText(keyPoints.get(i));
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
     * 布局 C：双列项目符号（左右各一列，中间分隔线）
     * 适合 7 条及以上，节省纵向空间
     */
    private void addTwoColumnLayout(XSLFSlide slide, List<String> keyPoints, ThemeConfig cfg) {
        int count = keyPoints.size();
        int leftCount = (count + 1) / 2;   // ceil(count/2)
        int rightCount = count - leftCount;

        double colH = 580.0;
        double fontSize = Math.max(15.0, Math.min(20.0, colH / leftCount / 3.2));

        // 左列
        XSLFTextBox leftBox = slide.createTextBox();
        leftBox.setAnchor(new Rectangle(60, 100, 570, 580));
        fillColumnBullets(leftBox, keyPoints.subList(0, leftCount), fontSize, colH, cfg);

        // 中间分隔线
        XSLFTextBox divider = slide.createTextBox();
        divider.setAnchor(new Rectangle(645, 120, 3, 540));
        fillTextBoxBackground(divider, cfg.accentColor);

        // 右列
        if (rightCount > 0) {
            XSLFTextBox rightBox = slide.createTextBox();
            rightBox.setAnchor(new Rectangle(660, 100, 570, 580));
            fillColumnBullets(rightBox, keyPoints.subList(leftCount, count), fontSize, colH, cfg);
        }
    }

    /** 辅助：向文本框填充带项目符号的段落列表 */
    private void fillColumnBullets(XSLFTextBox box, List<String> points,
                                   double fontSize, double areaH, ThemeConfig cfg) {
        int count = points.size();
        double lineH = fontSize * 1.35;
        double spaceBefore = Math.max(10.0, (areaH - count * lineH) / (count + 1));
        for (int i = 0; i < count; i++) {
            XSLFTextParagraph para = (i == 0)
                    ? box.getTextParagraphs().get(0)
                    : box.addNewTextParagraph();
            para.setBullet(true);
            para.setBulletCharacter("▸");
            para.setIndent(16.0);
            para.setSpaceBefore(spaceBefore);
            para.setLineSpacing(130.0);
            XSLFTextRun run = para.addNewTextRun();
            run.setText(points.get(i));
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
}

package com.ppt.infrastructure.rag.extractor;

import com.ppt.domain.port.TextExtractionPort;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 文本提取器：支持 PDF（Apache PDFBox）/ TXT / Markdown 三种格式。
 * 实现领域端口 {@link TextExtractionPort}。
 */
@Component
public class DocumentTextExtractor implements TextExtractionPort {

    private static final Logger log = LoggerFactory.getLogger(DocumentTextExtractor.class);

    /**
     * 从文件字节数组中提取纯文本。
     *
     * @param fileBytes 文件字节数组
     * @param fileName  文件名（用于判断格式）
     * @return 提取后的纯文本
     * @throws IOException 提取失败时抛出
     */
    public String extract(byte[] fileBytes, String fileName) throws IOException {
        String lowerName = fileName == null ? "" : fileName.toLowerCase();
        if (lowerName.endsWith(".pdf")) {
            return extractPdf(fileBytes);
        } else if (lowerName.endsWith(".txt")) {
            return extractText(fileBytes);
        } else if (lowerName.endsWith(".md") || lowerName.endsWith(".markdown")) {
            return extractMarkdown(fileBytes);
        } else {
            // 默认按纯文本处理
            log.warn("[TextExtractor] Unknown file type: {}, treating as plain text", fileName);
            return extractText(fileBytes);
        }
    }

    private String extractPdf(byte[] bytes) throws IOException {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(doc);
            log.debug("[TextExtractor] PDF extracted {} chars", text.length());
            return text.trim();
        }
    }

    private String extractText(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.UTF_8);
        log.debug("[TextExtractor] TXT extracted {} chars", text.length());
        return text.trim();
    }

    private String extractMarkdown(byte[] bytes) {
        // Markdown 直接作为纯文本使用，保留结构信息
        String text = new String(bytes, StandardCharsets.UTF_8);
        // 去除常见 Markdown 语法标记，保留可读文本
        text = text.replaceAll("#+\\s", "")                         // headings
                   .replaceAll("\\*{1,2}(.+?)\\*{1,2}", "$1")       // bold/italic
                   .replaceAll("`{1,3}[^`]*`{1,3}", "")              // code spans/blocks
                   .replaceAll("\\[([^\\]]+)\\]\\([^)]*\\)", "$1")   // links
                   .replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", "")      // images
                   .replaceAll("(?m)^[-*+]\\s", "")                  // list items
                   .replaceAll("\\n{3,}", "\n\n");                    // reduce excessive blank lines
        log.debug("[TextExtractor] Markdown extracted {} chars", text.length());
        return text.trim();
    }
}

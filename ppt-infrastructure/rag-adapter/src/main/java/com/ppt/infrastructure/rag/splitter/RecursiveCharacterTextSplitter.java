package com.ppt.infrastructure.rag.splitter;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 递归字符文本分块器（512 tokens / 64 overlap）。
 * <p>
 * 使用 LangChain4j {@link DocumentSplitters#recursive} 实现，
 * 以字符数近似 token 数（中文 1char≈1token，英文 4chars≈1token）。
 * 实际使用 512 字符 / 64 字符 overlap。
 */
@Component
public class RecursiveCharacterTextSplitter {

    /** 每个 chunk 的最大字符数（近似 512 tokens）。 */
    private static final int MAX_SEGMENT_SIZE = 512;

    /** 相邻 chunk 之间的重叠字符数（近似 64 tokens）。 */
    private static final int MAX_OVERLAP_SIZE = 64;

    private final DocumentSplitter splitter;

    public RecursiveCharacterTextSplitter() {
        this.splitter = DocumentSplitters.recursive(MAX_SEGMENT_SIZE, MAX_OVERLAP_SIZE);
    }

    /**
     * 将文本切分为 chunk 列表。
     *
     * @param text 原始文本
     * @return 切分后的 TextSegment 列表，每个包含 chunk 文本
     */
    public List<TextSegment> split(String text) {
        Document doc = Document.from(text);
        return splitter.split(doc);
    }
}

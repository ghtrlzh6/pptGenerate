package com.ppt.domain.port;

import java.io.IOException;

/**
 * 端口接口：文档文本提取
 * 实现由 rag-adapter 的 DocumentTextExtractor 提供。
 */
public interface TextExtractionPort {

    /**
     * 从文件字节数组中提取纯文本。
     *
     * @param fileBytes 文件字节数组
     * @param fileName  文件名（用于判断格式：.pdf / .txt / .md）
     * @return 提取后的纯文本
     * @throws IOException 提取失败时抛出
     */
    String extract(byte[] fileBytes, String fileName) throws IOException;
}

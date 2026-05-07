package com.ppt.domain.port;

import com.ppt.domain.model.PptTheme;

/**
 * 领域端口：PPTX 文件生成
 * 由基础设施层 ppt-generator-adapter 实现
 */
public interface PptGeneratorPort {

    /**
     * 根据已持久化的大纲数据生成 PPTX 字节流
     *
     * @param projectId 项目 UUID
     * @param theme     幻灯片主题风格
     * @return PPTX 文件的字节数组
     */
    byte[] generate(String projectId, PptTheme theme);
}

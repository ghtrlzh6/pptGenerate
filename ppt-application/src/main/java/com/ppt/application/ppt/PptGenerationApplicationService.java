package com.ppt.application.ppt;

import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.PptPreview;
import com.ppt.domain.model.PptTheme;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.port.PptGeneratorPort;
import com.ppt.domain.port.PptPreviewRenderPort;
import org.springframework.stereotype.Service;

/**
 * 应用服务：PPTX 文件生成
 */
@Service
public class PptGenerationApplicationService {

    private final PptGeneratorPort pptGeneratorPort;
    private final PptPreviewRenderPort pptPreviewRenderPort;
    private final OutlineProjectRepository projectRepository;

    public PptGenerationApplicationService(PptGeneratorPort pptGeneratorPort,
                                           PptPreviewRenderPort pptPreviewRenderPort,
                                           OutlineProjectRepository projectRepository) {
        this.pptGeneratorPort = pptGeneratorPort;
        this.pptPreviewRenderPort = pptPreviewRenderPort;
        this.projectRepository = projectRepository;
    }

    /**
     * 生成并返回 PPTX 字节流
     *
     * @param projectId 项目 UUID
     * @param theme     主题风格，默认 BLUE_BUSINESS
     * @return PPTX 字节数组
     */
    public byte[] generatePptx(String projectId, String theme) {
        // 校验项目存在
        projectRepository.findById(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        PptTheme pptTheme = parsePptTheme(theme);
        return pptGeneratorPort.generate(projectId, pptTheme);
    }

    public PptPreview previewPptx(String projectId, String theme) {
        byte[] pptxBytes = generatePptx(projectId, theme);
        return pptPreviewRenderPort.render(pptxBytes);
    }

    private PptTheme parsePptTheme(String theme) {
        if (theme == null || theme.isBlank()) {
            return PptTheme.BLUE_BUSINESS;
        }
        try {
            return PptTheme.valueOf(theme.toUpperCase());
        } catch (IllegalArgumentException e) {
            return PptTheme.BLUE_BUSINESS;
        }
    }
}

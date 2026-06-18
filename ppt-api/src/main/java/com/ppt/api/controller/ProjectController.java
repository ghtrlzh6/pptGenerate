package com.ppt.api.controller;

import com.ppt.api.dto.request.CreateProjectRequest;
import com.ppt.api.dto.response.ApiResponse;
import com.ppt.api.dto.response.PagedResponse;
import com.ppt.api.dto.response.PptPreviewResponse;
import com.ppt.api.dto.response.ProjectDetailResponse;
import com.ppt.api.dto.response.ProjectSummaryResponse;
import com.ppt.application.outline.OutlineApplicationService;
import com.ppt.application.ppt.PptGenerationApplicationService;
import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.enums.SourceType;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.OutlineChapter;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.model.PptPreview;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.port.TextExtractionPort;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST Controller：项目管理 API
 * Base path: /api/v1/projects
 */
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final OutlineApplicationService outlineApplicationService;
    private final OutlineProjectRepository projectRepository;
    private final PptGenerationApplicationService pptGenerationService;
    private final TextExtractionPort textExtractionPort;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "txt", "md", "markdown");

    public ProjectController(OutlineApplicationService outlineApplicationService,
                             OutlineProjectRepository projectRepository,
                             PptGenerationApplicationService pptGenerationService,
                             TextExtractionPort textExtractionPort) {
        this.outlineApplicationService = outlineApplicationService;
        this.projectRepository = projectRepository;
        this.pptGenerationService = pptGenerationService;
        this.textExtractionPort = textExtractionPort;
    }

    // ----------------------------------------------------------------
    // POST /projects/parse-document — 解析文档返回纯文本
    // ----------------------------------------------------------------

    @PostMapping(value = "/parse-document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> parseDocument(
            @RequestPart("file") MultipartFile file) throws Exception {

        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "文件不能为空");
        }
        String filename = file.getOriginalFilename();
        String ext = filename != null && filename.contains(".")
                ? filename.substring(filename.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "不支持的文件类型: " + ext + "，仅支持: pdf / txt / md");
        }
        String text = textExtractionPort.extract(file.getBytes(), filename);
        return ApiResponse.ok(Map.of("text", text, "fileName", filename, "length", text.length()));
    }

    // ----------------------------------------------------------------
    // POST /projects — 创建项目
    // ----------------------------------------------------------------

    @PostMapping
    public ResponseEntity<ApiResponse<ProjectSummaryResponse>> createProject(
            @Valid @RequestBody CreateProjectRequest req) {

        SourceType sourceType = parseEnum(SourceType.class, req.getSourceType(), "sourceType");
        PromptStrategy strategy = req.getPromptStrategy() != null
                ? parseEnum(PromptStrategy.class, req.getPromptStrategy(), "promptStrategy")
                : PromptStrategy.COT;
        ModelProvider provider = parseEnum(ModelProvider.class,
                req.getModelConfig().getProvider(), "modelConfig.provider");

        int pageCount = req.getTargetPageCount() != null ? req.getTargetPageCount() : 15;
        double temperature = req.getModelConfig().getTemperature() != null
                ? req.getModelConfig().getTemperature() : 0.7;

        OutlineProject project = outlineApplicationService.createProject(
                req.getTitle(), sourceType, req.getSourceText(),
                pageCount, req.getTargetAudience(), req.getLanguage(),
                strategy, provider, req.getModelConfig().getModelId(), temperature);

        ProjectSummaryResponse resp = ProjectSummaryResponse.of(
                project.getProjectId(), project.getTitle(),
                project.getStatus().name(),
                project.getModelProvider().name(),
                project.getPromptStrategy().name(),
                project.getCreatedAt() != null ? project.getCreatedAt() : LocalDateTime.now());

        return ResponseEntity.status(201).body(ApiResponse.ok(resp));
    }

    // ----------------------------------------------------------------
    // GET /projects — 分页查询
    // ----------------------------------------------------------------

    @GetMapping
    public ApiResponse<PagedResponse<ProjectSummaryResponse>> listProjects(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size) {

        int offset = page * size;
        List<OutlineProject> projects = projectRepository.findAll(offset, size);
        long total = projectRepository.count();

        List<ProjectSummaryResponse> items = projects.stream()
                .map(p -> ProjectSummaryResponse.of(
                        p.getProjectId(), p.getTitle(), p.getStatus().name(),
                        p.getModelProvider() != null ? p.getModelProvider().name() : null,
                        p.getPromptStrategy() != null ? p.getPromptStrategy().name() : null,
                        p.getCreatedAt()))
                .collect(Collectors.toList());

        return ApiResponse.ok(PagedResponse.of(total, page, size, items));
    }

    // ----------------------------------------------------------------
    // GET /projects/{projectId} — 项目详情
    // ----------------------------------------------------------------

    @GetMapping("/{projectId}")
    public ApiResponse<ProjectDetailResponse> getProject(@PathVariable("projectId") String projectId) {
        OutlineProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
        return ApiResponse.ok(toDetailResponse(project));
    }

    // ----------------------------------------------------------------
    // DELETE /projects/{projectId} — 软删除
    // ----------------------------------------------------------------

    @DeleteMapping("/{projectId}")
    public ApiResponse<Void> deleteProject(@PathVariable("projectId") String projectId) {
        projectRepository.findById(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));
        projectRepository.deleteById(projectId);
        return ApiResponse.ok(null);
    }

    // ----------------------------------------------------------------
    // GET /projects/{projectId}/export — 导出大纲
    // ----------------------------------------------------------------

    @GetMapping("/{projectId}/export")
    public ResponseEntity<?> exportProject(@PathVariable("projectId") String projectId,
                                           @RequestParam(defaultValue = "JSON") String format) {
        OutlineProject project = projectRepository.findByIdWithChapters(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        if ("MARKDOWN".equalsIgnoreCase(format)) {
            String markdown = buildMarkdown(project);
            return ResponseEntity.ok()
                    .header("Content-Type", "text/markdown; charset=UTF-8")
                    .header("Content-Disposition",
                            "attachment; filename=\"outline-" + projectId + ".md\"")
                    .body(markdown);
        }

        // JSON format — return outline structure
        return ResponseEntity.ok(ApiResponse.ok(buildOutlineJson(project)));
    }

    // ----------------------------------------------------------------
    // GET /projects/{projectId}/download/ppt — 下载 PPTX 文件
    // ----------------------------------------------------------------

    @GetMapping("/{projectId}/download/ppt")
    public ResponseEntity<byte[]> downloadPptx(
            @PathVariable("projectId") String projectId,
            @RequestParam(name = "theme", defaultValue = "BLUE_BUSINESS") String theme) {

        byte[] pptxBytes = pptGenerationService.generatePptx(projectId, theme);

        String filename = "ppt-" + projectId + ".pptx";
        return ResponseEntity.ok()
                .header("Content-Type",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation")
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .header("Content-Length", String.valueOf(pptxBytes.length))
                .body(pptxBytes);
    }

    @GetMapping("/{projectId}/preview/ppt")
    public ApiResponse<PptPreviewResponse> previewPptx(
            @PathVariable("projectId") String projectId,
            @RequestParam(name = "theme", defaultValue = "BLUE_BUSINESS") String theme) {

        PptPreview preview = pptGenerationService.previewPptx(projectId, theme);
        PptPreviewResponse response = new PptPreviewResponse();
        response.setProjectId(projectId);
        response.setTheme(theme);
        response.setSlideCount(preview.getSlideCount());
        response.setWidth(preview.getWidth());
        response.setHeight(preview.getHeight());
        response.setSlides(preview.getSlides().stream().map(slide -> {
            PptPreviewResponse.SlideDto dto = new PptPreviewResponse.SlideDto();
            dto.setPageNumber(slide.getPageNumber());
            dto.setImageUrl("data:" + slide.getContentType() + ";base64," + slide.getBase64());
            return dto;
        }).collect(Collectors.toList()));
        return ApiResponse.ok(response);
    }

    // ----------------------------------------------------------------
    // Private helpers
    // ----------------------------------------------------------------

    private ProjectDetailResponse toDetailResponse(OutlineProject p) {
        ProjectDetailResponse r = new ProjectDetailResponse();
        r.setProjectId(p.getProjectId());
        r.setTitle(p.getTitle());
        r.setStatus(p.getStatus().name());
        r.setSourceType(p.getSourceType() != null ? p.getSourceType().name() : null);
        r.setSourceText(p.getSourceText());
        r.setTargetPageCount(p.getTargetPageCount());
        r.setTargetAudience(p.getTargetAudience());
        r.setLanguage(p.getLanguage());
        r.setPromptStrategy(p.getPromptStrategy() != null ? p.getPromptStrategy().name() : null);
        r.setCreatedAt(p.getCreatedAt());
        r.setUpdatedAt(p.getUpdatedAt());

        if (p.getModelProvider() != null) {
            ProjectDetailResponse.ModelConfigDto mc = new ProjectDetailResponse.ModelConfigDto();
            mc.setProvider(p.getModelProvider().name());
            mc.setModelId(p.getModelId());
            mc.setTemperature(p.getModelTemperature() != null
                    ? p.getModelTemperature().doubleValue() : null);
            r.setModelConfig(mc);
        }
        return r;
    }

    private String buildMarkdown(OutlineProject project) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ").append(project.getTitle()).append("\n\n");
        if (project.getChapters() != null) {
            for (OutlineChapter chapter : project.getChapters()) {
                sb.append("## ").append(chapter.getChapterOrder())
                  .append(". ").append(chapter.getTitle()).append("\n\n");
                if (chapter.getPages() != null) {
                    for (OutlinePage page : chapter.getPages()) {
                        sb.append("### ").append(page.getHeadline()).append("\n\n");
                        if (page.getKeyPoints() != null) {
                            for (String kp : page.getKeyPoints()) {
                                sb.append("- ").append(kp).append("\n");
                            }
                        }
                        sb.append("\n");
                    }
                }
            }
        }
        return sb.toString();
    }

    private Object buildOutlineJson(OutlineProject project) {
        // Reuse OutlineResponse structure
        com.ppt.api.dto.response.OutlineResponse outline = new com.ppt.api.dto.response.OutlineResponse();
        outline.setProjectId(project.getProjectId());
        outline.setPromptStrategy(project.getPromptStrategy() != null ? project.getPromptStrategy().name() : null);
        outline.setModelProvider(project.getModelProvider() != null ? project.getModelProvider().name() : null);
        outline.setModelId(project.getModelId());
        outline.setGeneratedAt(project.getUpdatedAt());
        if (project.getChapters() != null) {
            outline.setChapters(project.getChapters().stream().map(ch -> {
                com.ppt.api.dto.response.OutlineResponse.ChapterDto cdto =
                        new com.ppt.api.dto.response.OutlineResponse.ChapterDto();
                cdto.setChapterId(ch.getChapterId());
                cdto.setOrder(ch.getChapterOrder());
                cdto.setTitle(ch.getTitle());
                cdto.setSpeakerNotes(ch.getSpeakerNotes());
                if (ch.getPages() != null) {
                    cdto.setPages(ch.getPages().stream().map(pg -> {
                        com.ppt.api.dto.response.OutlineResponse.PageDto pdto =
                                new com.ppt.api.dto.response.OutlineResponse.PageDto();
                        pdto.setPageId(pg.getPageId());
                        pdto.setOrder(pg.getPageOrder());
                        pdto.setHeadline(pg.getHeadline());
                        pdto.setKeyPoints(pg.getKeyPoints());
                        pdto.setContentStatus(pg.getContentStatus() != null ? pg.getContentStatus().name() : null);
                        return pdto;
                    }).collect(Collectors.toList()));
                }
                return cdto;
            }).collect(Collectors.toList()));
        }
        return outline;
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumClass, String value, String fieldName) {
        try {
            return Enum.valueOf(enumClass, value.toUpperCase());
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    fieldName + ": invalid value '" + value + "'");
        }
    }
}

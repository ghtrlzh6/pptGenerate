package com.ppt.api.controller;

import com.ppt.api.dto.request.GenerateOutlineRequest;
import com.ppt.api.dto.response.ApiResponse;
import com.ppt.api.dto.response.GenerateJobResponse;
import com.ppt.api.dto.response.OutlineResponse;
import com.ppt.application.job.SseEmitterRegistry;
import com.ppt.application.outline.OutlineApplicationService;
import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.EnrichedContent;
import com.ppt.domain.model.OutlineChapter;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.domain.port.PageContentRepository;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller：大纲生成 API
 * Base path: /api/v1/projects/{projectId}/outlines
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/outlines")
public class OutlineController {

    private final OutlineApplicationService outlineApplicationService;
    private final OutlineProjectRepository projectRepository;
    private final PageContentRepository pageContentRepository;
    private final SseEmitterRegistry sseEmitterRegistry;
    public OutlineController(OutlineApplicationService outlineApplicationService,
                             OutlineProjectRepository projectRepository,
                             PageContentRepository pageContentRepository,
                             SseEmitterRegistry sseEmitterRegistry) {
        this.outlineApplicationService = outlineApplicationService;
        this.projectRepository = projectRepository;
        this.pageContentRepository = pageContentRepository;
        this.sseEmitterRegistry = sseEmitterRegistry;
    }

    // ----------------------------------------------------------------
    // POST /projects/{projectId}/outlines/generate — 触发大纲生成
    // ----------------------------------------------------------------

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<GenerateJobResponse>> generate(
            @PathVariable("projectId") String projectId,
            @RequestBody(required = false) GenerateOutlineRequest req) {

        if (req == null) req = new GenerateOutlineRequest();

        PromptStrategy strategy = req.getPromptStrategy() != null
                ? parseEnum(PromptStrategy.class, req.getPromptStrategy(), "promptStrategy") : null;
        ModelProvider provider = req.getModelProvider() != null
                ? parseEnum(ModelProvider.class, req.getModelProvider(), "modelProvider") : null;
        int pageCount = req.getTargetPageCount() != null ? req.getTargetPageCount() : 0;

        String jobId = outlineApplicationService.triggerGenerate(
                projectId, strategy, provider, req.getModelId(), pageCount, req.getTargetAudience());

        return ResponseEntity.status(202)
                .body(ApiResponse.ok(GenerateJobResponse.of(jobId, projectId)));
    }

    // ----------------------------------------------------------------
    // GET /projects/{projectId}/outlines/generate/stream — SSE 订阅
    // ----------------------------------------------------------------

    @GetMapping(value = "/generate/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamGeneration(@PathVariable("projectId") String projectId,
                                       @RequestParam("jobId") String jobId) {
        return sseEmitterRegistry.create(jobId);
    }

    // ----------------------------------------------------------------
    // GET /projects/{projectId}/outlines — 获取大纲
    // ----------------------------------------------------------------

    @GetMapping
    public ApiResponse<OutlineResponse> getOutline(@PathVariable("projectId") String projectId) {
        OutlineProject project = projectRepository.findByIdWithChapters(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        if (project.getStatus() == OutlineProject.ProjectStatus.CREATED
                || project.getStatus() == OutlineProject.ProjectStatus.OUTLINE_GENERATING) {
            throw new BusinessException(ErrorCode.OUTLINE_NOT_GENERATED);
        }

        return ApiResponse.ok(toOutlineResponse(project));
    }

    // ----------------------------------------------------------------
    // PUT /projects/{projectId}/outlines — 手动编辑保存大纲
    // ----------------------------------------------------------------

    @PutMapping
    public ApiResponse<Void> updateOutline(@PathVariable("projectId") String projectId,
                                           @RequestBody OutlineResponse outlineRequest) {
        OutlineProject project = projectRepository.findByIdWithChapters(projectId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PROJECT_NOT_FOUND));

        if (outlineRequest.getChapters() != null) {
            List<OutlineChapter> chapters = outlineRequest.getChapters().stream().map(cdto -> {
                OutlineChapter chapter = OutlineChapter.of(
                        cdto.getChapterId() != null ? cdto.getChapterId()
                                : java.util.UUID.randomUUID().toString(),
                        projectId, cdto.getOrder(), cdto.getTitle());
                chapter.setSpeakerNotes(cdto.getSpeakerNotes());
                if (cdto.getPages() != null) {
                    cdto.getPages().forEach(pdto -> {
                        OutlinePage page = OutlinePage.of(
                                pdto.getPageId() != null ? pdto.getPageId()
                                        : java.util.UUID.randomUUID().toString(),
                                chapter.getChapterId(), projectId,
                                pdto.getOrder(), pdto.getHeadline(), pdto.getKeyPoints());
                        page.setContentStatus(parseContentStatus(pdto.getContentStatus()));
                        chapter.addPage(page);
                    });
                }
                return chapter;
            }).collect(Collectors.toList());
            project.setChapters(chapters);
        }
        projectRepository.save(project);
        return ApiResponse.ok(null);
    }

    // ----------------------------------------------------------------
    // Private helpers
    // ----------------------------------------------------------------

    private OutlineResponse toOutlineResponse(OutlineProject project) {
        OutlineResponse r = new OutlineResponse();
        r.setProjectId(project.getProjectId());
        r.setPromptStrategy(project.getPromptStrategy() != null
                ? project.getPromptStrategy().name() : null);
        r.setModelProvider(project.getModelProvider() != null
                ? project.getModelProvider().name() : null);
        r.setModelId(project.getModelId());
        r.setGeneratedAt(project.getUpdatedAt() != null
                ? project.getUpdatedAt() : LocalDateTime.now());

        if (project.getChapters() != null) {
            r.setChapters(project.getChapters().stream().map(ch -> {
                OutlineResponse.ChapterDto cdto = new OutlineResponse.ChapterDto();
                cdto.setChapterId(ch.getChapterId());
                cdto.setOrder(ch.getChapterOrder());
                cdto.setTitle(ch.getTitle());
                cdto.setSpeakerNotes(ch.getSpeakerNotes());
                if (ch.getPages() != null) {
                    cdto.setPages(ch.getPages().stream().map(pg -> {
                        OutlineResponse.PageDto pdto = new OutlineResponse.PageDto();
                        pdto.setPageId(pg.getPageId());
                        pdto.setOrder(pg.getPageOrder());
                        pdto.setHeadline(pg.getHeadline());
                        pdto.setKeyPoints(pg.getKeyPoints());
                        String cs = pg.getContentStatus() != null
                                ? pg.getContentStatus().name() : "PENDING";
                        pdto.setContentStatus(cs);

                        // Populate enriched content if available
                        if (OutlinePage.ContentStatus.ENRICHED.name().equals(cs)) {
                            pageContentRepository.findContentByPageId(pg.getPageId())
                                    .ifPresent(ec -> {
                                        pdto.setEnrichedText(ec.getEnrichedText());
                                        if (ec.getCitations() != null) {
                                            pdto.setCitations(ec.getCitations().stream()
                                                    .map(c -> {
                                                        OutlineResponse.CitationDto dto = new OutlineResponse.CitationDto();
                                                        dto.setIndex(c.getIndex());
                                                        dto.setSource(c.getSource());
                                                        dto.setChunkId(c.getChunkId());
                                                        dto.setRelevance(c.getRelevance());
                                                        return dto;
                                                    }).collect(Collectors.toList()));
                                        }
                                    });
                        }
                        return pdto;
                    }).collect(Collectors.toList()));
                }
                return cdto;
            }).collect(Collectors.toList()));
        }
        return r;
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumClass, String value, String fieldName) {
        try {
            return Enum.valueOf(enumClass, value.toUpperCase());
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    fieldName + ": invalid value '" + value + "'");
        }
    }

    private OutlinePage.ContentStatus parseContentStatus(String value) {
        if (value == null || value.isBlank()) {
            return OutlinePage.ContentStatus.PENDING;
        }
        try {
            return OutlinePage.ContentStatus.valueOf(value.toUpperCase());
        } catch (Exception e) {
            return OutlinePage.ContentStatus.PENDING;
        }
    }
}


package com.ppt.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.enums.SourceType;
import com.ppt.domain.model.OutlineChapter;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.domain.port.OutlineProjectRepository;
import com.ppt.infrastructure.persistence.dataobject.PptChapterDO;
import com.ppt.infrastructure.persistence.dataobject.PptPageDO;
import com.ppt.infrastructure.persistence.dataobject.PptProjectDO;
import com.ppt.infrastructure.persistence.mapper.PptChapterMapper;
import com.ppt.infrastructure.persistence.mapper.PptPageMapper;
import com.ppt.infrastructure.persistence.mapper.PptProjectMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 持久化适配器：实现领域端口 {@link OutlineProjectRepository}
 * <p>
 * 职责：领域对象（OutlineProject/Chapter/Page）与数据对象（DO）之间的双向转换，
 * 以及对 ppt_project / ppt_chapter / ppt_page 三张表的 CRUD 操作。
 */
@Repository
public class OutlineProjectRepositoryImpl implements OutlineProjectRepository {

    private final PptProjectMapper projectMapper;
    private final PptChapterMapper chapterMapper;
    private final PptPageMapper    pageMapper;

    public OutlineProjectRepositoryImpl(PptProjectMapper projectMapper,
                                        PptChapterMapper chapterMapper,
                                        PptPageMapper pageMapper) {
        this.projectMapper = projectMapper;
        this.chapterMapper = chapterMapper;
        this.pageMapper    = pageMapper;
    }

    // ----------------------------------------------------------------
    // Save（insert or update，以 project_id 区分）
    // ----------------------------------------------------------------

    @Override
    @Transactional
    public void save(OutlineProject project) {
        // 1. upsert project 行
        PptProjectDO existing = selectProjectByBusinessId(project.getProjectId());
        if (existing == null) {
            PptProjectDO pdo = toProjectDO(project);
            pdo.setCreatedAt(LocalDateTime.now());
            pdo.setUpdatedAt(LocalDateTime.now());
            projectMapper.insert(pdo);
        } else {
            PptProjectDO pdo = toProjectDO(project);
            pdo.setId(existing.getId());
            pdo.setUpdatedAt(LocalDateTime.now());
            projectMapper.updateById(pdo);
        }

        // 2. 删除旧章节及其页面，重新写入（简单全量覆盖策略）
        if (project.getChapters() != null && !project.getChapters().isEmpty()) {
            // 删除旧页面
            pageMapper.delete(new LambdaQueryWrapper<PptPageDO>()
                    .eq(PptPageDO::getProjectId, project.getProjectId()));
            // 删除旧章节
            chapterMapper.delete(new LambdaQueryWrapper<PptChapterDO>()
                    .eq(PptChapterDO::getProjectId, project.getProjectId()));

            // 插入新章节及其页面
            for (OutlineChapter chapter : project.getChapters()) {
                PptChapterDO cdo = toChapterDO(chapter);
                cdo.setCreatedAt(LocalDateTime.now());
                cdo.setUpdatedAt(LocalDateTime.now());
                chapterMapper.insert(cdo);

                if (chapter.getPages() != null) {
                    for (OutlinePage page : chapter.getPages()) {
                        PptPageDO pdo = toPageDO(page);
                        pdo.setCreatedAt(LocalDateTime.now());
                        pdo.setUpdatedAt(LocalDateTime.now());
                        pageMapper.insert(pdo);
                    }
                }
            }
        }
    }

    // ----------------------------------------------------------------
    // findById（不含章节）
    // ----------------------------------------------------------------

    @Override
    public Optional<OutlineProject> findById(String projectId) {
        PptProjectDO pdo = selectProjectByBusinessId(projectId);
        if (pdo == null) return Optional.empty();
        return Optional.of(toDomain(pdo, Collections.emptyList()));
    }

    // ----------------------------------------------------------------
    // findByIdWithChapters（含完整聚合）
    // ----------------------------------------------------------------

    @Override
    public Optional<OutlineProject> findByIdWithChapters(String projectId) {
        PptProjectDO pdo = selectProjectByBusinessId(projectId);
        if (pdo == null) return Optional.empty();

        // 查章节
        List<PptChapterDO> chapterDOs = chapterMapper.selectList(
                new LambdaQueryWrapper<PptChapterDO>()
                        .eq(PptChapterDO::getProjectId, projectId)
                        .orderByAsc(PptChapterDO::getChapterOrder));

        // 查页面（按 chapter_id 分组）
        List<PptPageDO> pageDOs = pageMapper.selectList(
                new LambdaQueryWrapper<PptPageDO>()
                        .eq(PptPageDO::getProjectId, projectId)
                        .orderByAsc(PptPageDO::getPageOrder));

        // 组装章节 → 页面
        List<OutlineChapter> chapters = chapterDOs.stream().map(cdo -> {
            List<OutlinePage> pages = pageDOs.stream()
                    .filter(pg -> cdo.getChapterId().equals(pg.getChapterId()))
                    .map(this::toPageDomain)
                    .collect(Collectors.toList());
            OutlineChapter chapter = toChapterDomain(cdo);
            chapter.setPages(pages);
            return chapter;
        }).collect(Collectors.toList());

        return Optional.of(toDomain(pdo, chapters));
    }

    // ----------------------------------------------------------------
    // findAll（分页）
    // ----------------------------------------------------------------

    @Override
    public List<OutlineProject> findAll(int offset, int limit) {
        List<PptProjectDO> list = projectMapper.selectList(
                new LambdaQueryWrapper<PptProjectDO>()
                        .isNull(PptProjectDO::getDeletedAt)
                        .orderByDesc(PptProjectDO::getCreatedAt)
                        .last("LIMIT " + limit + " OFFSET " + offset));
        return list.stream()
                .map(pdo -> toDomain(pdo, Collections.emptyList()))
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // count
    // ----------------------------------------------------------------

    @Override
    public long count() {
        return projectMapper.selectCount(
                new LambdaQueryWrapper<PptProjectDO>()
                        .isNull(PptProjectDO::getDeletedAt));
    }

    // ----------------------------------------------------------------
    // updateStatus
    // ----------------------------------------------------------------

    @Override
    @Transactional
    public void updateStatus(String projectId, OutlineProject.ProjectStatus status) {
        projectMapper.update(null,
                new LambdaUpdateWrapper<PptProjectDO>()
                        .eq(PptProjectDO::getProjectId, projectId)
                        .isNull(PptProjectDO::getDeletedAt)
                        .set(PptProjectDO::getStatus, status.name())
                        .set(PptProjectDO::getUpdatedAt, LocalDateTime.now()));
    }

    // ----------------------------------------------------------------
    // deleteById（软删除）
    // ----------------------------------------------------------------

    @Override
    @Transactional
    public void deleteById(String projectId) {
        projectMapper.update(null,
                new LambdaUpdateWrapper<PptProjectDO>()
                        .eq(PptProjectDO::getProjectId, projectId)
                        .isNull(PptProjectDO::getDeletedAt)
                        .set(PptProjectDO::getDeletedAt, LocalDateTime.now()));
    }

    // ----------------------------------------------------------------
    // findPagesByProjectId
    // ----------------------------------------------------------------

    @Override
    public List<OutlinePage> findPagesByProjectId(String projectId) {
        List<PptPageDO> pageDOs = pageMapper.selectList(
                new LambdaQueryWrapper<PptPageDO>()
                        .eq(PptPageDO::getProjectId, projectId)
                        .orderByAsc(PptPageDO::getPageOrder));
        return pageDOs.stream().map(this::toPageDomain).collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // updatePageContentStatus
    // ----------------------------------------------------------------

    @Override
    @Transactional
    public void updatePageContentStatus(String pageId, OutlinePage.ContentStatus status) {
        pageMapper.update(null,
                new LambdaUpdateWrapper<PptPageDO>()
                        .eq(PptPageDO::getPageId, pageId)
                        .set(PptPageDO::getContentStatus, status.name())
                        .set(PptPageDO::getUpdatedAt, LocalDateTime.now()));
    }

    // ----------------------------------------------------------------
    // 私有辅助：查询
    // ----------------------------------------------------------------

    private PptProjectDO selectProjectByBusinessId(String projectId) {
        return projectMapper.selectOne(
                new LambdaQueryWrapper<PptProjectDO>()
                        .eq(PptProjectDO::getProjectId, projectId)
                        .isNull(PptProjectDO::getDeletedAt));
    }

    // ----------------------------------------------------------------
    // 私有辅助：DO → 领域对象
    // ----------------------------------------------------------------

    private OutlineProject toDomain(PptProjectDO pdo, List<OutlineChapter> chapters) {
        OutlineProject p = new OutlineProject();
        p.setProjectId(pdo.getProjectId());
        p.setTitle(pdo.getTitle());
        p.setDescription(pdo.getDescription());
        p.setSourceType(SourceType.valueOf(pdo.getSourceType()));
        p.setSourceText(pdo.getSourceText());
        p.setStatus(OutlineProject.ProjectStatus.valueOf(pdo.getStatus()));
        p.setTargetPageCount(pdo.getTargetPageCount() != null ? pdo.getTargetPageCount() : 15);
        p.setTargetAudience(pdo.getTargetAudience());
        p.setLanguage(pdo.getLanguage());
        p.setPromptStrategy(PromptStrategy.valueOf(pdo.getPromptStrategy()));
        p.setModelProvider(ModelProvider.valueOf(pdo.getModelProvider()));
        p.setModelId(pdo.getModelId());
        p.setModelTemperature(pdo.getModelTemperature());
        p.setModelTopP(pdo.getModelTopP());
        p.setCreatedBy(pdo.getCreatedBy());
        p.setCreatedAt(pdo.getCreatedAt());
        p.setUpdatedAt(pdo.getUpdatedAt());
        p.setChapters(chapters);
        return p;
    }

    private OutlineChapter toChapterDomain(PptChapterDO cdo) {
        OutlineChapter c = new OutlineChapter();
        c.setChapterId(cdo.getChapterId());
        c.setProjectId(cdo.getProjectId());
        c.setChapterOrder(cdo.getChapterOrder());
        c.setTitle(cdo.getTitle());
        c.setSpeakerNotes(cdo.getSpeakerNotes());
        c.setCreatedAt(cdo.getCreatedAt());
        c.setUpdatedAt(cdo.getUpdatedAt());
        return c;
    }

    private OutlinePage toPageDomain(PptPageDO pdo) {
        OutlinePage p = new OutlinePage();
        p.setPageId(pdo.getPageId());
        p.setChapterId(pdo.getChapterId());
        p.setProjectId(pdo.getProjectId());
        p.setPageOrder(pdo.getPageOrder());
        p.setHeadline(pdo.getHeadline());
        p.setKeyPoints(pdo.getKeyPoints() != null ? pdo.getKeyPoints() : Collections.emptyList());
        p.setSpeakerNotes(pdo.getSpeakerNotes());
        p.setContentStatus(OutlinePage.ContentStatus.valueOf(pdo.getContentStatus()));
        p.setCreatedAt(pdo.getCreatedAt());
        p.setUpdatedAt(pdo.getUpdatedAt());
        return p;
    }

    // ----------------------------------------------------------------
    // 私有辅助：领域对象 → DO
    // ----------------------------------------------------------------

    private PptProjectDO toProjectDO(OutlineProject p) {
        PptProjectDO pdo = new PptProjectDO();
        pdo.setProjectId(p.getProjectId());
        pdo.setTitle(p.getTitle() != null ? p.getTitle() : "");
        pdo.setDescription(p.getDescription());
        pdo.setSourceType(p.getSourceType() != null ? p.getSourceType().name() : SourceType.TOPIC.name());
        pdo.setSourceText(p.getSourceText() != null ? p.getSourceText() : "");
        pdo.setStatus(p.getStatus() != null ? p.getStatus().name() : OutlineProject.ProjectStatus.CREATED.name());
        pdo.setTargetPageCount(p.getTargetPageCount());
        pdo.setTargetAudience(p.getTargetAudience());
        pdo.setLanguage(p.getLanguage() != null ? p.getLanguage() : "ZH");
        pdo.setPromptStrategy(p.getPromptStrategy() != null ? p.getPromptStrategy().name() : PromptStrategy.COT.name());
        pdo.setModelProvider(p.getModelProvider() != null ? p.getModelProvider().name() : ModelProvider.DEEPSEEK.name());
        pdo.setModelId(p.getModelId() != null ? p.getModelId() : "");
        pdo.setModelTemperature(p.getModelTemperature());
        pdo.setModelTopP(p.getModelTopP());
        pdo.setCreatedBy(p.getCreatedBy());
        return pdo;
    }

    private PptChapterDO toChapterDO(OutlineChapter c) {
        PptChapterDO cdo = new PptChapterDO();
        cdo.setChapterId(c.getChapterId());
        cdo.setProjectId(c.getProjectId());
        cdo.setChapterOrder(c.getChapterOrder());
        cdo.setTitle(c.getTitle());
        cdo.setSpeakerNotes(c.getSpeakerNotes());
        return cdo;
    }

    private PptPageDO toPageDO(OutlinePage p) {
        PptPageDO pdo = new PptPageDO();
        pdo.setPageId(p.getPageId());
        pdo.setChapterId(p.getChapterId());
        pdo.setProjectId(p.getProjectId());
        pdo.setPageOrder(p.getPageOrder());
        pdo.setHeadline(p.getHeadline());
        pdo.setKeyPoints(p.getKeyPoints());
        pdo.setSpeakerNotes(p.getSpeakerNotes());
        pdo.setContentStatus(p.getContentStatus() != null
                ? p.getContentStatus().name()
                : OutlinePage.ContentStatus.PENDING.name());
        return pdo;
    }
}

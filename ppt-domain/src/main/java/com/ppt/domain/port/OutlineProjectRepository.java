package com.ppt.domain.port;

import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;

import java.util.List;
import java.util.Optional;

/**
 * 端口接口：大纲项目仓储
 * 由基础设施层（persistence-adapter）实现，遵循六边形架构：
 * 领域层只依赖此接口，不依赖具体 ORM 实现。
 */
public interface OutlineProjectRepository {

    /**
     * 保存项目（新增或更新）
     *
     * @param project 项目聚合根（含章节和页面）
     */
    void save(OutlineProject project);

    /**
     * 根据业务主键查询项目（不含章节/页面集合）
     *
     * @param projectId 项目 UUID
     * @return 项目，不存在时返回 empty
     */
    Optional<OutlineProject> findById(String projectId);

    /**
     * 根据业务主键查询项目（含章节和页面完整聚合）
     *
     * @param projectId 项目 UUID
     * @return 完整项目聚合，不存在时返回 empty
     */
    Optional<OutlineProject> findByIdWithChapters(String projectId);

    /**
     * 分页查询项目列表（未软删除）
     *
     * @param offset 偏移量
     * @param limit  每页数量
     * @return 项目列表（不含章节/页面）
     */
    List<OutlineProject> findAll(int offset, int limit);

    /**
     * 统计项目总数（未软删除）
     *
     * @return 数量
     */
    long count();

    /**
     * 软删除项目
     *
     * @param projectId 项目 UUID
     */
    void deleteById(String projectId);

    /**
     * 更新项目状态
     *
     * @param projectId 项目 UUID
     * @param status    新状态
     */
    void updateStatus(String projectId, OutlineProject.ProjectStatus status);

    /**
     * 查询项目下所有页面（不含章节）
     *
     * @param projectId 项目 UUID
     * @return 页面列表，按章节和页面顺序排序
     */
    List<OutlinePage> findPagesByProjectId(String projectId);

    /**
     * 更新单个页面的内容补全状态
     *
     * @param pageId 页面 UUID
     * @param status 新状态
     */
    void updatePageContentStatus(String pageId, OutlinePage.ContentStatus status);
}

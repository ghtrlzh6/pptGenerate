package com.ppt.infrastructure.persistence.repository;

import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.common.enums.SourceType;
import com.ppt.domain.model.OutlineChapter;
import com.ppt.domain.model.OutlinePage;
import com.ppt.domain.model.OutlineProject;
import com.ppt.infrastructure.persistence.mapper.PptChapterMapper;
import com.ppt.infrastructure.persistence.mapper.PptPageMapper;
import com.ppt.infrastructure.persistence.mapper.PptProjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Session 1.5 集成测试：{@link OutlineProjectRepositoryImpl}
 * <p>
 * 使用 H2 内存数据库（MySQL 兼容模式），验证：
 * <ul>
 *   <li>保存含 3 章/9 页的项目聚合</li>
 *   <li>按 projectId 查询完整聚合（含章节/页面）</li>
 *   <li>章节数、页面数、keyPoints 内容正确</li>
 *   <li>软删除后查询返回 empty</li>
 * </ul>
 */
@SpringBootTest(classes = OutlineProjectRepositoryImplTest.TestApp.class)
@ActiveProfiles("test")
class OutlineProjectRepositoryImplTest {

    @SpringBootApplication
    @MapperScan("com.ppt.infrastructure.persistence.mapper")
    static class TestApp {}

    @Autowired
    private OutlineProjectRepositoryImpl repository;

    @Autowired
    private PptProjectMapper projectMapper;

    @Autowired
    private PptChapterMapper chapterMapper;

    @Autowired
    private PptPageMapper pageMapper;

    // ----------------------------------------------------------------
    // 测试数据构造
    // ----------------------------------------------------------------

    private OutlineProject buildProject(String projectId) {
        OutlineProject project = new OutlineProject();
        project.setProjectId(projectId);
        project.setTitle("碳中和战略 PPT");
        project.setDescription("面向企业决策者的碳中和讲解");
        project.setSourceType(SourceType.TOPIC);
        project.setSourceText("碳中和");
        project.setStatus(OutlineProject.ProjectStatus.OUTLINE_DONE);
        project.setTargetPageCount(15);
        project.setTargetAudience("企业决策者");
        project.setLanguage("ZH");
        project.setPromptStrategy(PromptStrategy.COT);
        project.setModelProvider(ModelProvider.DEEPSEEK);
        project.setModelId("deepseek-chat");
        project.setModelTemperature(new BigDecimal("0.70"));
        project.setModelTopP(new BigDecimal("0.90"));
        return project;
    }

    private List<OutlineChapter> buildChapters(String projectId) {
        // 3 章，每章 3 页
        OutlineChapter c1 = OutlineChapter.of(UUID.randomUUID().toString(), projectId, 1, "第一章：碳中和背景");
        c1.addPage(OutlinePage.of(UUID.randomUUID().toString(), c1.getChapterId(), projectId, 1,
                "全球气候变化", Arrays.asList("温室气体排放", "巴黎协定目标", "1.5°C 临界点")));
        c1.addPage(OutlinePage.of(UUID.randomUUID().toString(), c1.getChapterId(), projectId, 2,
                "中国双碳政策", Arrays.asList("2030年碳达峰", "2060年碳中和", "国家战略部署")));
        c1.addPage(OutlinePage.of(UUID.randomUUID().toString(), c1.getChapterId(), projectId, 3,
                "行业影响分析", Arrays.asList("高碳行业转型压力", "绿色机遇", "企业合规要求")));

        OutlineChapter c2 = OutlineChapter.of(UUID.randomUUID().toString(), projectId, 2, "第二章：实现路径");
        c2.addPage(OutlinePage.of(UUID.randomUUID().toString(), c2.getChapterId(), projectId, 1,
                "能源结构转型", Arrays.asList("可再生能源占比提升", "煤电退出时间表", "储能技术发展")));
        c2.addPage(OutlinePage.of(UUID.randomUUID().toString(), c2.getChapterId(), projectId, 2,
                "节能减排措施", Arrays.asList("工业流程优化", "建筑节能改造", "交通电气化")));
        c2.addPage(OutlinePage.of(UUID.randomUUID().toString(), c2.getChapterId(), projectId, 3,
                "碳汇与CCUS", Arrays.asList("森林碳汇", "碳捕集技术", "蓝碳生态系统")));

        OutlineChapter c3 = OutlineChapter.of(UUID.randomUUID().toString(), projectId, 3, "第三章：企业行动");
        c3.addPage(OutlinePage.of(UUID.randomUUID().toString(), c3.getChapterId(), projectId, 1,
                "碳盘查与报告", Arrays.asList("GHG Protocol", "范围一二三排放", "ESG信息披露")));
        c3.addPage(OutlinePage.of(UUID.randomUUID().toString(), c3.getChapterId(), projectId, 2,
                "减排路线图", Arrays.asList("基准年设定", "减排目标制定", "行动计划分解")));
        c3.addPage(OutlinePage.of(UUID.randomUUID().toString(), c3.getChapterId(), projectId, 3,
                "绿色供应链", Arrays.asList("供应商减排要求", "产品碳足迹标签", "循环经济实践")));

        return Arrays.asList(c1, c2, c3);
    }

    // ----------------------------------------------------------------
    // 测试用例
    // ----------------------------------------------------------------

    @Test
    @DisplayName("保存含3章9页的项目后，findByIdWithChapters 返回完整聚合且数据一致")
    void save_and_findByIdWithChapters_returnsCompleteAggregate() {
        String projectId = UUID.randomUUID().toString();
        OutlineProject project = buildProject(projectId);
        List<OutlineChapter> chapters = buildChapters(projectId);
        project.setChapters(chapters);

        // 保存
        repository.save(project);

        // 查询
        Optional<OutlineProject> found = repository.findByIdWithChapters(projectId);

        assertThat(found).isPresent();
        OutlineProject saved = found.get();

        // 项目基本字段
        assertThat(saved.getProjectId()).isEqualTo(projectId);
        assertThat(saved.getTitle()).isEqualTo("碳中和战略 PPT");
        assertThat(saved.getStatus()).isEqualTo(OutlineProject.ProjectStatus.OUTLINE_DONE);
        assertThat(saved.getModelProvider()).isEqualTo(ModelProvider.DEEPSEEK);

        // 章节数
        assertThat(saved.getChapters()).hasSize(3);

        // 章节顺序
        assertThat(saved.getChapters().get(0).getChapterOrder()).isEqualTo(1);
        assertThat(saved.getChapters().get(1).getChapterOrder()).isEqualTo(2);
        assertThat(saved.getChapters().get(2).getChapterOrder()).isEqualTo(3);

        // 总页面数
        int totalPages = saved.getChapters().stream()
                .mapToInt(c -> c.getPages().size())
                .sum();
        assertThat(totalPages).isEqualTo(9);

        // keyPoints 正确反序列化
        OutlineChapter firstChapter = saved.getChapters().get(0);
        OutlinePage firstPage = firstChapter.getPages().get(0);
        assertThat(firstPage.getHeadline()).isEqualTo("全球气候变化");
        assertThat(firstPage.getKeyPoints()).containsExactly("温室气体排放", "巴黎协定目标", "1.5°C 临界点");
        assertThat(firstPage.getContentStatus()).isEqualTo(OutlinePage.ContentStatus.PENDING);
    }

    @Test
    @DisplayName("findById 不含章节，仅返回项目基本信息")
    void findById_returnsProjectWithoutChapters() {
        String projectId = UUID.randomUUID().toString();
        OutlineProject project = buildProject(projectId);
        project.setChapters(buildChapters(projectId));
        repository.save(project);

        Optional<OutlineProject> found = repository.findById(projectId);

        assertThat(found).isPresent();
        assertThat(found.get().getProjectId()).isEqualTo(projectId);
        assertThat(found.get().getChapters()).isEmpty();
    }

    @Test
    @DisplayName("count 返回未软删除项目数；deleteById 软删除后 findById 返回 empty")
    void count_and_softDelete_works() {
        String projectId = UUID.randomUUID().toString();
        OutlineProject project = buildProject(projectId);
        repository.save(project);

        long beforeDelete = repository.count();
        assertThat(beforeDelete).isGreaterThanOrEqualTo(1L);

        // 软删除
        repository.deleteById(projectId);

        // 再次查询应为 empty
        Optional<OutlineProject> afterDelete = repository.findById(projectId);
        assertThat(afterDelete).isEmpty();

        // count 减少
        assertThat(repository.count()).isEqualTo(beforeDelete - 1);
    }

    @Test
    @DisplayName("重复 save 同一 projectId 执行 update，不产生重复行")
    void save_twice_updatesExistingRow() {
        String projectId = UUID.randomUUID().toString();
        OutlineProject project = buildProject(projectId);
        repository.save(project);

        // 修改状态后再次 save
        project.setStatus(OutlineProject.ProjectStatus.CONTENT_DONE);
        repository.save(project);

        long rowCount = projectMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<
                        com.ppt.infrastructure.persistence.dataobject.PptProjectDO>()
                        .eq(com.ppt.infrastructure.persistence.dataobject.PptProjectDO::getProjectId, projectId));
        assertThat(rowCount).isEqualTo(1L);

        Optional<OutlineProject> found = repository.findById(projectId);
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(OutlineProject.ProjectStatus.CONTENT_DONE);
    }
}

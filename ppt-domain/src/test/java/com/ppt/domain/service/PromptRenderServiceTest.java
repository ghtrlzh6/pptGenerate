package com.ppt.domain.service;

import com.ppt.domain.model.PromptTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Session 1.2 验证测试：
 * PromptRenderService 能正确渲染 COT 策略中文模板中的 FreeMarker 变量。
 *
 * <p>测试无需 Spring 上下文，直接 new 实例即可运行。
 */
class PromptRenderServiceTest {

    /** COT 策略 ZH User Prompt 模板（内容来自 V3 Flyway 迁移 / docs/prompts/outline.md §2） */
    private static final String COT_USER_TEMPLATE =
            "请为以下主题生成 PPT 大纲：\n\n" +
            "主题：${sourceText}\n" +
            "目标受众：${targetAudience}\n" +
            "目标页数：约 ${targetPageCount} 页\n" +
            "语言：中文\n\n" +
            "请直接输出 JSON，不要包含任何额外文字或 markdown 代码块标记。";

    /** COT 策略 ZH System Prompt 模板（节选，含关键变量标记用于扩展验证） */
    private static final String COT_SYSTEM_TEMPLATE =
            "你是一位资深 PPT 叙事设计专家，擅长将复杂主题转化为清晰、有说服力的结构化演示大纲。\n\n" +
            "【输出格式要求】\n" +
            "- 必须严格输出合法 JSON，禁止输出任何解释性文字、markdown代码块标记\n" +
            "- 章节数：3-10 个；每章页数：1-8 页；每页要点：1-6 条\n" +
            "- 每个要点须为独立的、可陈述的事实或论点，不超过 30 字\n\n" +
            "【思维链步骤】\n" +
            "Step 1: 识别主题域与核心议题（是什么、为什么重要、给谁看）\n" +
            "Step 2: 提炼 3-5 个一级叙事主线，形成章节骨架\n" +
            "Step 3: 为每章规划 2-5 页，每页聚焦单一论点\n" +
            "Step 4: 为每页提炼 3-5 个具体、可量化的支撑要点\n" +
            "Step 5: 检查整体叙事弧度：是否有开篇→展开→高潮→结论的逻辑闭环";

    private PromptRenderService renderService;

    @BeforeEach
    void setUp() {
        renderService = new PromptRenderService();
    }

    // ----------------------------------------------------------------
    // 核心验证：变量渲染正确性
    // ----------------------------------------------------------------

    @Test
    @DisplayName("COT 策略 ZH User Prompt：${sourceText} 变量渲染正确")
    void should_render_sourceText_variable() {
        Map<String, Object> variables = buildCotVariables("碳中和与绿色转型", "企业 CFO", 15);

        String rendered = renderService.render(COT_USER_TEMPLATE, variables);

        assertAll("sourceText 渲染验证",
                () -> assertTrue(rendered.contains("碳中和与绿色转型"),
                        "渲染结果应包含 sourceText 值"),
                () -> assertFalse(rendered.contains("${sourceText}"),
                        "渲染结果不应包含未替换的占位符 ${sourceText}")
        );
    }

    @Test
    @DisplayName("COT 策略 ZH User Prompt：${targetAudience} 变量渲染正确")
    void should_render_targetAudience_variable() {
        Map<String, Object> variables = buildCotVariables("人工智能医疗应用", "医院管理层", 12);

        String rendered = renderService.render(COT_USER_TEMPLATE, variables);

        assertAll("targetAudience 渲染验证",
                () -> assertTrue(rendered.contains("医院管理层"),
                        "渲染结果应包含 targetAudience 值"),
                () -> assertFalse(rendered.contains("${targetAudience}"),
                        "渲染结果不应包含未替换的占位符 ${targetAudience}")
        );
    }

    @Test
    @DisplayName("COT 策略 ZH User Prompt：${targetPageCount} 变量渲染正确")
    void should_render_targetPageCount_variable() {
        Map<String, Object> variables = buildCotVariables("供应链数字化转型", "制造业 CTO", 10);

        String rendered = renderService.render(COT_USER_TEMPLATE, variables);

        assertAll("targetPageCount 渲染验证",
                () -> assertTrue(rendered.contains("10"),
                        "渲染结果应包含 targetPageCount 值"),
                () -> assertFalse(rendered.contains("${targetPageCount}"),
                        "渲染结果不应包含未替换的占位符 ${targetPageCount}")
        );
    }

    @Test
    @DisplayName("COT 策略 ZH：全量变量渲染，结果不含任何 FreeMarker 占位符")
    void should_render_all_variables_with_no_placeholders_remaining() {
        Map<String, Object> variables = buildCotVariables("碳中和", "企业 CFO", 15);

        String rendered = renderService.render(COT_USER_TEMPLATE, variables);

        assertFalse(rendered.contains("${"),
                "渲染结果不应含任何残余的 FreeMarker 占位符");
        assertTrue(rendered.contains("碳中和"), "包含 sourceText");
        assertTrue(rendered.contains("企业 CFO"), "包含 targetAudience");
        assertTrue(rendered.contains("15"), "包含 targetPageCount");
    }

    // ----------------------------------------------------------------
    // renderBoth 验证
    // ----------------------------------------------------------------

    @Test
    @DisplayName("renderBoth 同时渲染 System + User 模板")
    void should_render_both_system_and_user_templates() {
        PromptTemplate template = buildCotTemplate();
        Map<String, Object> variables = buildCotVariables("量子计算", "科技投资人", 8);

        PromptRenderService.RenderedPrompt result = renderService.renderBoth(template, variables);

        assertNotNull(result.getSystemPrompt(), "System Prompt 不为 null");
        assertNotNull(result.getUserPrompt(), "User Prompt 不为 null");
        assertFalse(result.getUserPrompt().contains("${"), "User Prompt 无残余占位符");
        assertTrue(result.getUserPrompt().contains("量子计算"), "User Prompt 含 sourceText");
        assertTrue(result.getUserPrompt().contains("科技投资人"), "User Prompt 含 targetAudience");
        // System Prompt 无变量，直接断言不含占位符
        assertFalse(result.getSystemPrompt().contains("${"), "System Prompt 无残余占位符");
    }

    // ----------------------------------------------------------------
    // 缓存 Key 验证
    // ----------------------------------------------------------------

    @Test
    @DisplayName("PromptTemplate.buildCacheKey 格式符合规范 prompt:template:{genType}:{strategy}:{lang}")
    void should_build_cache_key_in_correct_format() {
        String key = PromptTemplate.buildCacheKey("OUTLINE", "COT", "ZH");

        assertEquals("prompt:template:outline:cot:zh", key,
                "Cache Key 应全小写且以冒号分隔");
    }

    @Test
    @DisplayName("PromptTemplate.buildCacheKey 对不同参数生成不同 Key")
    void should_generate_different_keys_for_different_params() {
        String keyCot    = PromptTemplate.buildCacheKey("OUTLINE", "COT", "ZH");
        String keyFewShot = PromptTemplate.buildCacheKey("OUTLINE", "FEW_SHOT", "ZH");
        String keyEn     = PromptTemplate.buildCacheKey("OUTLINE", "COT", "EN");

        assertNotEquals(keyCot, keyFewShot, "COT 与 FEW_SHOT 的 Key 不同");
        assertNotEquals(keyCot, keyEn,      "ZH 与 EN 的 Key 不同");
    }

    // ----------------------------------------------------------------
    // 异常场景
    // ----------------------------------------------------------------

    @Test
    @DisplayName("模板内容为空时抛出 BusinessException")
    void should_throw_when_template_is_blank() {
        assertThrows(com.ppt.common.exception.BusinessException.class,
                () -> renderService.render("", Map.of()),
                "空模板应抛出 BusinessException");
    }

    // ----------------------------------------------------------------
    // 工具方法
    // ----------------------------------------------------------------

    private Map<String, Object> buildCotVariables(String sourceText,
                                                   String targetAudience,
                                                   int targetPageCount) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("sourceText", sourceText);
        vars.put("targetAudience", targetAudience);
        vars.put("targetPageCount", targetPageCount);
        return vars;
    }

    private PromptTemplate buildCotTemplate() {
        PromptTemplate t = new PromptTemplate();
        t.setGenType("OUTLINE");
        t.setPromptStrategy("COT");
        t.setLanguage("ZH");
        t.setSystemTemplate(COT_SYSTEM_TEMPLATE);
        t.setUserTemplate(COT_USER_TEMPLATE);
        return t;
    }

    // ----------------------------------------------------------------
    // Session 3.2 验证：FEW_SHOT 策略渲染结果包含示例输入输出文本
    // ----------------------------------------------------------------

    private static final String FEW_SHOT_SYSTEM_TEMPLATE =
            "你是一位资深 PPT 叙事设计专家。请参考以下示例的风格和结构，为用户的主题生成 PPT 大纲。\n\n" +
            "【输出格式要求】\n" +
            "- 必须严格输出合法 JSON，禁止输出任何解释性文字\n" +
            "- 章节数：3-10，每章页数：1-8，每页要点：1-6 条，每条要点≤30字\n\n" +
            "${fewShotExamplesText}";

    private static final String FEW_SHOT_USER_TEMPLATE =
            "请参考以上示例风格，为以下主题生成 PPT 大纲：\n\n" +
            "主题：${sourceText}\n" +
            "目标受众：${targetAudience}\n" +
            "目标页数：约 ${targetPageCount} 页\n\n" +
            "仅输出 JSON，不含任何解释或代码块标记。";

    /** 模拟数据库中存储的 FEW_SHOT few_shot_examples JSON */
    private static final String FEW_SHOT_EXAMPLES_JSON =
            "[" +
            "{\"input\":\"碳中和政策对企业的影响，目标受众：企业 CFO，目标页数：12\"," +
            " \"output\":\"{\\\"chapters\\\":[{\\\"order\\\":1,\\\"title\\\":\\\"碳中和政策背景\\\"}]}\"}," +
            "{\"input\":\"供应链数字化转型，目标受众：制造业 CTO，目标页数：10\"," +
            " \"output\":\"{\\\"chapters\\\":[{\\\"order\\\":1,\\\"title\\\":\\\"数字化转型现状\\\"}]}\"}" +
            "]";

    @Test
    @DisplayName("Session 3.2: FEW_SHOT 策略渲染结果中包含示例输入输出文本")
    void should_render_few_shot_examples_into_system_prompt() {
        PromptTemplate template = new PromptTemplate();
        template.setGenType("OUTLINE");
        template.setPromptStrategy("FEW_SHOT");
        template.setLanguage("ZH");
        template.setSystemTemplate(FEW_SHOT_SYSTEM_TEMPLATE);
        template.setUserTemplate(FEW_SHOT_USER_TEMPLATE);
        template.setFewShotExamples(FEW_SHOT_EXAMPLES_JSON);

        Map<String, Object> variables = buildCotVariables("人工智能在医疗领域的应用", "医院管理层", 15);

        PromptRenderService.RenderedPrompt result = renderService.renderBoth(template, variables);

        // 验证 System Prompt 包含示例输入/输出文本
        assertAll("FEW_SHOT 策略渲染验证",
                () -> assertTrue(result.getSystemPrompt().contains("碳中和政策对企业的影响"),
                        "System Prompt 应包含示例1的输入文本"),
                () -> assertTrue(result.getSystemPrompt().contains("供应链数字化转型"),
                        "System Prompt 应包含示例2的输入文本"),
                () -> assertTrue(result.getSystemPrompt().contains("碳中和政策背景"),
                        "System Prompt 应包含示例1的输出JSON内容"),
                () -> assertTrue(result.getSystemPrompt().contains("数字化转型现状"),
                        "System Prompt 应包含示例2的输出JSON内容"),
                () -> assertFalse(result.getSystemPrompt().contains("${fewShotExamplesText}"),
                        "System Prompt 不应含残余占位符"),
                () -> assertTrue(result.getUserPrompt().contains("人工智能在医疗领域的应用"),
                        "User Prompt 应包含 sourceText"),
                () -> assertTrue(result.getUserPrompt().contains("医院管理层"),
                        "User Prompt 应包含 targetAudience")
        );
    }

    @Test
    @DisplayName("Session 3.2: COT_FEW_SHOT 策略 — 示例含推理注释时渲染正确")
    void should_render_cot_few_shot_examples_with_reasoning() {
        PromptTemplate template = new PromptTemplate();
        template.setGenType("OUTLINE");
        template.setPromptStrategy("COT_FEW_SHOT");
        template.setLanguage("ZH");
        template.setSystemTemplate(FEW_SHOT_SYSTEM_TEMPLATE);
        template.setUserTemplate(FEW_SHOT_USER_TEMPLATE);
        // 含 reasoning 字段的 few_shot_examples
        template.setFewShotExamples(
                "[{\"input\":\"AI医疗，目标受众：院长，目标页数：15\"," +
                " \"reasoning\":\"Step1: 主题=医疗AI\\\\nStep2: 结构=背景→技术→方案\"," +
                " \"output\":\"{\\\"chapters\\\":[{\\\"order\\\":1,\\\"title\\\":\\\"AI医疗全景\\\"}]}\"}]");

        Map<String, Object> variables = buildCotVariables("量子计算", "科技投资人", 10);

        PromptRenderService.RenderedPrompt result = renderService.renderBoth(template, variables);

        assertAll("COT_FEW_SHOT 推理注释渲染验证",
                () -> assertTrue(result.getSystemPrompt().contains("// Step1"),
                        "推理过程应以注释形式出现在 System Prompt 中"),
                () -> assertTrue(result.getSystemPrompt().contains("AI医疗全景"),
                        "示例输出内容应包含在 System Prompt 中"),
                () -> assertFalse(result.getSystemPrompt().contains("${"),
                        "System Prompt 不含残余占位符")
        );
    }
}

package com.ppt.infrastructure.llm.integration;

import com.ppt.common.enums.ModelProvider;
import com.ppt.common.enums.PromptStrategy;
import com.ppt.domain.model.GeneratedOutline;
import com.ppt.domain.model.PromptTemplate;
import com.ppt.domain.port.LlmOutputValidatorPort;
import com.ppt.domain.port.PromptTemplatePort;
import com.ppt.domain.service.LlmRetryService;
import com.ppt.domain.service.OutlineGenerationDomainService;
import com.ppt.domain.service.PromptRenderService;
import com.ppt.infrastructure.llm.adapter.LangChain4jLlmAdapter;
import com.ppt.infrastructure.llm.validator.OutlineJsonSchemaValidator;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 集成测试：{@link OutlineGenerationDomainService}（真实调用 DeepSeek）
 *
 * <p>运行前置条件：
 * <ul>
 *   <li>设置环境变量 {@code DEEPSEEK_API_KEY} 为有效的 DeepSeek API Key</li>
 *   <li>网络可连接 DeepSeek API（api.deepseek.com）</li>
 * </ul>
 *
 * <p>若未设置环境变量，测试自动跳过（不影响 CI/CD 常规构建）。
 */
@Tag("integration")
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".+")
class OutlineGenerationDomainServiceIntegrationTest {

    private static final String DEEPSEEK_BASE_URL = "https://api.deepseek.com/v1";
    private static final String DEEPSEEK_MODEL    = "deepseek-chat";

    private OutlineGenerationDomainService domainService;

    @BeforeEach
    void setUp() {
        // 真实 DeepSeek 模型
        String apiKey = System.getenv("DEEPSEEK_API_KEY");
        ChatLanguageModel chatModel = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(DEEPSEEK_BASE_URL)
                .modelName(DEEPSEEK_MODEL)
                .temperature(0.7)
                .maxTokens(4096)
                .timeout(Duration.ofSeconds(120))
                .maxRetries(1)   // 禁用 LangChain4j 内置重试；应用层重试由 LlmRetryService 负责
                .build();

        // 适配器（实现 LlmPort）
        LangChain4jLlmAdapter llmAdapter = new LangChain4jLlmAdapter(
                chatModel, chatModel, chatModel);

        // 校验器（实现 LlmOutputValidatorPort）
        OutlineJsonSchemaValidator validator = new OutlineJsonSchemaValidator();

        // 重试服务
        LlmRetryService retryService = new LlmRetryService(llmAdapter, validator);

        // Prompt 模板（内联 COT 模板，无需 DB）
        PromptTemplatePort templatePort = (genType, strategy, language) ->
                Optional.of(buildCotTemplate());

        // Prompt 渲染服务
        PromptRenderService renderService = new PromptRenderService();

        domainService = new OutlineGenerationDomainService(
                templatePort, renderService, llmAdapter, validator, retryService);
    }

    @Test
    @DisplayName("输入'碳中和'，DeepSeek 返回合法 GeneratedOutline，章节数在 [3,10] 范围内")
    void generateOutline_carbonNeutral_returnsValidOutline() {
        GeneratedOutline outline = domainService.generateOutline(
                "test-project-id",
                "碳中和",
                "企业决策者",
                15,
                PromptStrategy.COT,
                ModelProvider.DEEPSEEK,
                "deepseek-chat",
                0.7,
                0.9);

        assertThat(outline).isNotNull();
        assertThat(outline.getChapters()).isNotEmpty();
        assertThat(outline.chapterCount())
                .as("章节数应在 [3,10] 范围内")
                .isBetween(3, 10);
        assertThat(outline.totalPageCount())
                .as("总页数应大于0")
                .isPositive();

        // 验证每章至少有1页
        outline.getChapters().forEach(chapter -> {
            assertThat(chapter.getPages())
                    .as("章节 [" + chapter.getTitle() + "] 应至少有1页")
                    .isNotEmpty();
            // 验证每页至少有1个要点
            chapter.getPages().forEach(page ->
                assertThat(page.getKeyPoints())
                        .as("页面 [" + page.getHeadline() + "] 应至少有1个要点")
                        .isNotEmpty());
        });
    }

    // ----------------------------------------------------------------
    // 内联 COT 模板（与 DB 中的 outline_cot_zh 一致）
    // ----------------------------------------------------------------
    private static PromptTemplate buildCotTemplate() {
        PromptTemplate t = new PromptTemplate();
        t.setTemplateId("inline-cot-test");
        t.setTemplateName("outline_cot_zh");
        t.setGenType("OUTLINE");
        t.setPromptStrategy("COT");
        t.setLanguage("ZH");
        t.setSystemTemplate(COT_SYSTEM_TEMPLATE);
        t.setUserTemplate(COT_USER_TEMPLATE);
        return t;
    }

    private static final String COT_SYSTEM_TEMPLATE = """
你是一位资深 PPT 叙事设计专家，擅长将复杂主题转化为清晰、有说服力的结构化演示大纲。

【输出格式要求】
- 必须严格输出合法 JSON，禁止输出任何解释性文字、markdown代码块标记
- 章节数：3-10 个；每章页数：1-8 页；每页要点：1-6 条
- 每个要点须为独立的、可陈述的事实或论点，不超过 30 字

【思维链步骤 — 请在内部按以下步骤推理，但最终只输出 JSON】
Step 1: 识别主题域与核心议题（是什么、为什么重要、给谁看）
Step 2: 提炼 3-5 个一级叙事主线，形成章节骨架（遵循"总-分-总"或"问题-分析-方案"结构）
Step 3: 为每章规划 2-5 页，每页聚焦单一论点，避免内容重叠
Step 4: 为每页提炼 3-5 个具体、可量化的支撑要点（优先使用数据、案例、对比）
Step 5: 检查整体叙事弧度：是否有开篇→展开→高潮→结论的逻辑闭环

【输出 JSON 结构】
{
  "chapters": [
    {
      "order": 1,
      "title": "章节标题（≤20字）",
      "speakerNotes": "本章演讲者备注（≤50字）",
      "pages": [
        {
          "order": 1,
          "headline": "页面标题（≤15字）",
          "keyPoints": ["要点1（≤30字）", "要点2", "要点3"]
        }
      ]
    }
  ]
}
""";

    private static final String COT_USER_TEMPLATE = """
请为以下主题生成 PPT 大纲：

主题：${sourceText}
目标受众：${targetAudience}
目标页数：约 ${targetPageCount} 页
语言：中文

请直接输出 JSON，不要包含任何额外文字或 markdown 代码块标记。
""";
}

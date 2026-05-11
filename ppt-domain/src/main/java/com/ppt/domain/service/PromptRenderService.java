package com.ppt.domain.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.PromptTemplate;
import freemarker.cache.StringTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;

import java.io.IOException;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 领域服务：Prompt 模板 FreeMarker 渲染
 * <p>
 * 职责：接收 FreeMarker 格式的模板字符串 + 变量 Map，输出渲染后的字符串。
 * 不依赖 Spring（无 @Service），可在单元测试中直接实例化。
 * <p>
 * 使用方式：
 * <pre>
 *   PromptRenderService renderer = new PromptRenderService();
 *   String rendered = renderer.render(template.getUserTemplate(), Map.of(
 *       "sourceText", "碳中和",
 *       "targetAudience", "企业CFO",
 *       "targetPageCount", 15
 *   ));
 * </pre>
 */
public class PromptRenderService {

    /** FreeMarker 配置（线程安全，可复用） */
    private final Configuration freemarkerConfig;

    /** 已编译模板缓存（templateContent → Template），避免重复解析 */
    private final ConcurrentHashMap<String, Template> compiledTemplateCache = new ConcurrentHashMap<>();

    private final ObjectMapper objectMapper = new ObjectMapper();

    public PromptRenderService() {
        this.freemarkerConfig = buildFreemarkerConfig();
    }

    // ----------------------------------------------------------------
    // 核心渲染方法
    // ----------------------------------------------------------------

    /**
     * 渲染单个模板字符串
     *
     * @param templateContent FreeMarker 格式的模板字符串（如 "主题：${sourceText}"）
     * @param variables       变量 Map（key=变量名，value=变量值）
     * @return 渲染后的字符串
     * @throws BusinessException 模板语法错误或变量缺失时抛出
     */
    public String render(String templateContent, Map<String, Object> variables) {
        if (templateContent == null || templateContent.isBlank()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "模板内容不能为空");
        }
        try {
            Template template = getOrCompileTemplate(templateContent);
            StringWriter writer = new StringWriter();
            template.process(variables, writer);
            return writer.toString();
        } catch (TemplateException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "Prompt 模板渲染失败（变量错误）：" + e.getMessage());
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "Prompt 模板渲染 IO 异常：" + e.getMessage());
        }
    }

    /**
     * 渲染 PromptTemplate 的 system 和 user 两段模板。
     * <p>
     * 若模板含 {@code few_shot_examples} 字段，则自动将其格式化为可读文本，
     * 并以 {@code fewShotExamplesText} 变量注入，供模板中 {@code ${fewShotExamplesText}} 占位符使用。
     *
     * @param promptTemplate 模板实体（含 systemTemplate 和 userTemplate）
     * @param variables      变量 Map（调用方传入的业务变量）
     * @return 渲染结果包装对象
     */
    public RenderedPrompt renderBoth(PromptTemplate promptTemplate, Map<String, Object> variables) {
        Map<String, Object> enrichedVars = new HashMap<>(variables);

        // 注入 fewShotExamplesText（若模板包含 few_shot_examples 字段）
        String fewShotJson = promptTemplate.getFewShotExamples();
        if (fewShotJson != null && !fewShotJson.isBlank()) {
            enrichedVars.put("fewShotExamplesText", formatFewShotExamples(fewShotJson));
        } else {
            // 模板可能使用 ${fewShotExamplesText}，给个空字符串避免渲染报错
            enrichedVars.putIfAbsent("fewShotExamplesText", "");
        }

        String system = render(promptTemplate.getSystemTemplate(), enrichedVars);
        String user = render(promptTemplate.getUserTemplate(), enrichedVars);
        return new RenderedPrompt(system, user);
    }

    /**
     * 将 few_shot_examples JSON 格式化为可读的示例文本块。
     * <p>
     * 输入格式：[{input: "...", reasoning: "..."（可选）, output: "..."}]
     * 输出格式：
     * <pre>
     * 【示例 1】
     * 输入：...
     * // 推理过程（可选）
     * 输出：{...JSON...}
     * </pre>
     */
    public String formatFewShotExamples(String fewShotJson) {
        try {
            List<Map<String, Object>> examples = objectMapper.readValue(
                    fewShotJson, new TypeReference<List<Map<String, Object>>>() {});
            if (examples == null || examples.isEmpty()) return "";

            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < examples.size(); i++) {
                Map<String, Object> ex = examples.get(i);
                sb.append("【示例 ").append(i + 1).append("】\n");
                sb.append("输入：").append(ex.getOrDefault("input", "")).append("\n");

                Object reasoning = ex.get("reasoning");
                if (reasoning != null && !reasoning.toString().isBlank()) {
                    // 将 reasoning 中的 \n 换行符转为实际换行，并添加注释前缀
                    String reasoningText = reasoning.toString().replace("\\n", "\n");
                    for (String line : reasoningText.split("\n")) {
                        sb.append("// ").append(line).append("\n");
                    }
                }
                Object outputObj = ex.getOrDefault("output", "");
                String outputStr;
                if (outputObj instanceof String) {
                    outputStr = (String) outputObj;
                } else {
                    try {
                        outputStr = objectMapper.writeValueAsString(outputObj);
                    } catch (Exception jsonEx) {
                        outputStr = outputObj.toString();
                    }
                }
                sb.append("输出：\n").append(outputStr).append("\n\n");
            }
            return sb.toString().trim();
        } catch (Exception e) {
            // 解析失败时返回空，不影响主流程
            return "";
        }
    }

    // ----------------------------------------------------------------
    // 内部工具
    // ----------------------------------------------------------------

    /**
     * 从缓存获取或编译模板
     * 使用模板内容的哈希值作为 key（FreeMarker StringTemplateLoader 要求唯一 name）
     */
    private Template getOrCompileTemplate(String templateContent) throws IOException {
        return compiledTemplateCache.computeIfAbsent(templateContent, content -> {
            try {
                // 为每段内容生成唯一名称（哈希值）
                String templateName = "tpl_" + Integer.toHexString(content.hashCode());
                StringTemplateLoader loader = new StringTemplateLoader();
                loader.putTemplate(templateName, content);

                Configuration cfg = buildFreemarkerConfig();
                cfg.setTemplateLoader(loader);
                return cfg.getTemplate(templateName);
            } catch (IOException e) {
                throw new RuntimeException("FreeMarker 模板编译失败：" + e.getMessage(), e);
            }
        });
    }

    /**
     * 构建 FreeMarker Configuration（UTF-8，关闭自动转义）
     */
    private static Configuration buildFreemarkerConfig() {
        Configuration cfg = new Configuration(Configuration.VERSION_2_3_33);
        cfg.setDefaultEncoding("UTF-8");
        // 关闭自动 HTML 转义（Prompt 是纯文本，不是 HTML）
        cfg.setOutputEncoding("UTF-8");
        // 对于未定义变量，不静默忽略，而是在渲染时报错
        cfg.setTemplateExceptionHandler(freemarker.template.TemplateExceptionHandler.RETHROW_HANDLER);
        return cfg;
    }

    // ----------------------------------------------------------------
    // 返回值对象
    // ----------------------------------------------------------------

    /**
     * 渲染后的 Prompt 对（system + user）
     */
    public static class RenderedPrompt {
        private final String systemPrompt;
        private final String userPrompt;

        public RenderedPrompt(String systemPrompt, String userPrompt) {
            this.systemPrompt = systemPrompt;
            this.userPrompt = userPrompt;
        }

        public String getSystemPrompt() { return systemPrompt; }
        public String getUserPrompt() { return userPrompt; }
    }
}

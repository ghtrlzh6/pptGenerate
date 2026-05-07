package com.ppt.domain.service;

import com.ppt.common.exception.BusinessException;
import com.ppt.common.exception.ErrorCode;
import com.ppt.domain.model.PromptTemplate;
import freemarker.cache.StringTemplateLoader;
import freemarker.template.Configuration;
import freemarker.template.Template;
import freemarker.template.TemplateException;

import java.io.IOException;
import java.io.StringWriter;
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
     * 渲染 PromptTemplate 的 system 和 user 两段模板
     *
     * @param promptTemplate 模板实体（含 systemTemplate 和 userTemplate）
     * @param variables      变量 Map
     * @return 渲染结果包装对象
     */
    public RenderedPrompt renderBoth(PromptTemplate promptTemplate, Map<String, Object> variables) {
        String system = render(promptTemplate.getSystemTemplate(), variables);
        String user = render(promptTemplate.getUserTemplate(), variables);
        return new RenderedPrompt(system, user);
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

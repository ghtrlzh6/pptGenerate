package com.ppt.bootstrap.config;

import com.ppt.domain.port.LlmOutputValidatorPort;
import com.ppt.domain.port.LlmPort;
import com.ppt.domain.port.PromptTemplatePort;
import com.ppt.domain.service.ContentCondensationService;
import com.ppt.domain.service.LlmRetryService;
import com.ppt.domain.service.OutlineGenerationDomainService;
import com.ppt.domain.service.PromptRenderService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 领域服务 Spring 配置。
 *
 * <p>领域层不依赖 Spring，因此在 bootstrap 模块统一将纯 Java 领域服务声明为 Spring Bean。
 */
@Configuration
public class DomainServiceConfig {

    @Bean
    public PromptRenderService promptRenderService() {
        return new PromptRenderService();
    }

    @Bean
    public LlmRetryService llmRetryService(LlmPort llmPort, LlmOutputValidatorPort validator) {
        return new LlmRetryService(llmPort, validator);
    }

    @Bean
    public ContentCondensationService contentCondensationService(
            PromptTemplatePort promptTemplatePort,
            PromptRenderService promptRenderService,
            LlmPort llmPort) {
        return new ContentCondensationService(promptTemplatePort, promptRenderService, llmPort);
    }

    @Bean
    public OutlineGenerationDomainService outlineGenerationDomainService(
            PromptTemplatePort promptTemplatePort,
            PromptRenderService promptRenderService,
            LlmPort llmPort,
            LlmOutputValidatorPort validator,
            LlmRetryService llmRetryService) {
        return new OutlineGenerationDomainService(
                promptTemplatePort, promptRenderService, llmPort, validator, llmRetryService);
    }
}

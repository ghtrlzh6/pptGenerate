package com.ppt.infrastructure.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ppt.domain.model.PromptTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存适配器：Prompt 模板缓存
 *
 * <p>Key 格式：{@code prompt:template:{genType}:{strategy}:{lang}}（全小写）
 * <p>TTL：10 分钟
 * <p>Value：PromptTemplate JSON 序列化字符串
 */
@Component
public class PromptTemplateCache {

    /** 缓存 TTL：10 分钟 */
    private static final long TTL_MINUTES = 10L;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public PromptTemplateCache(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    // ----------------------------------------------------------------
    // 读缓存
    // ----------------------------------------------------------------

    /**
     * 从 Redis 读取 Prompt 模板
     *
     * @param genType        生成类型（如 OUTLINE）
     * @param promptStrategy 策略（如 COT）
     * @param language       语言（如 ZH）
     * @return 缓存命中时返回模板，缺失时返回 empty
     */
    public Optional<PromptTemplate> get(String genType, String promptStrategy, String language) {
        String key = buildKey(genType, promptStrategy, language);
        String json = redisTemplate.opsForValue().get(key);
        if (json == null || json.isBlank()) {
            return Optional.empty();
        }
        try {
            PromptTemplate template = objectMapper.readValue(json, PromptTemplate.class);
            return Optional.of(template);
        } catch (JsonProcessingException e) {
            // 反序列化失败则视为缓存未命中，日志由调用方决定是否记录
            return Optional.empty();
        }
    }

    // ----------------------------------------------------------------
    // 写缓存
    // ----------------------------------------------------------------

    /**
     * 将 Prompt 模板写入 Redis，TTL 10 分钟
     *
     * @param template 模板领域对象
     */
    public void put(PromptTemplate template) {
        String key = buildKey(template.getGenType(),
                template.getPromptStrategy(),
                template.getLanguage());
        try {
            String json = objectMapper.writeValueAsString(template);
            redisTemplate.opsForValue().set(key, json, TTL_MINUTES, TimeUnit.MINUTES);
        } catch (JsonProcessingException e) {
            // 序列化失败不影响主流程，静默忽略（调用方可降级走 DB）
        }
    }

    // ----------------------------------------------------------------
    // 删缓存
    // ----------------------------------------------------------------

    /**
     * 主动失效指定模板的缓存（如模板更新时调用）
     */
    public void evict(String genType, String promptStrategy, String language) {
        redisTemplate.delete(buildKey(genType, promptStrategy, language));
    }

    // ----------------------------------------------------------------
    // 工具
    // ----------------------------------------------------------------

    /**
     * 构建 Redis Key，格式：{@code prompt:template:{genType}:{strategy}:{lang}}
     */
    public static String buildKey(String genType, String promptStrategy, String language) {
        return PromptTemplate.buildCacheKey(genType, promptStrategy, language);
    }
}

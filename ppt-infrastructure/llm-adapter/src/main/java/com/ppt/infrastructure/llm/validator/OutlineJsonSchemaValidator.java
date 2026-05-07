package com.ppt.infrastructure.llm.validator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.ppt.domain.port.LlmOutputValidatorPort;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * 大纲 JSON Schema 校验器（实现领域端口 {@link LlmOutputValidatorPort}）。
 * 使用 networknt json-schema-validator（Draft-07），校验 LLM 输出是否符合大纲结构约束。
 *
 * <p>校验规则（来自 docs/prompts/outline.md §5）：
 * <ul>
 *   <li>chapters 数组：3-10 个章节</li>
 *   <li>每章 pages 数组：1-8 页</li>
 *   <li>每页 keyPoints 数组：1-6 条，每条 ≤60 字</li>
 * </ul>
 */
@Component
public class OutlineJsonSchemaValidator implements LlmOutputValidatorPort {

    private static final String SCHEMA_JSON = """
            {
              "$schema": "http://json-schema.org/draft-07/schema#",
              "type": "object",
              "required": ["chapters"],
              "properties": {
                "chapters": {
                  "type": "array",
                  "minItems": 3,
                  "maxItems": 10,
                  "items": {
                    "type": "object",
                    "required": ["order", "title", "pages"],
                    "properties": {
                      "order":        { "type": "integer", "minimum": 1 },
                      "title":        { "type": "string",  "maxLength": 30 },
                      "speakerNotes": { "type": "string",  "maxLength": 100 },
                      "pages": {
                        "type": "array",
                        "minItems": 1,
                        "maxItems": 8,
                        "items": {
                          "type": "object",
                          "required": ["order", "headline", "keyPoints"],
                          "properties": {
                            "order":     { "type": "integer", "minimum": 1 },
                            "headline":  { "type": "string",  "maxLength": 30 },
                            "keyPoints": {
                              "type": "array",
                              "minItems": 1,
                              "maxItems": 6,
                              "items": { "type": "string", "maxLength": 60 }
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
            """;

    private final JsonSchema schema;
    private final ObjectMapper objectMapper;

    public OutlineJsonSchemaValidator() {
        this.objectMapper = new ObjectMapper();
        JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
        this.schema = factory.getSchema(SCHEMA_JSON);
    }

    /**
     * 校验 LLM 原始输出字符串是否为合法大纲 JSON。
     *
     * @param rawJson LLM 返回的原始 JSON 字符串
     * @return 校验结果（合法时 isValid=true，violations 为空）
     */
    @Override
    public LlmOutputValidatorPort.ValidationResult validate(String rawJson) {
        try {
            JsonNode node = objectMapper.readTree(rawJson);
            Set<ValidationMessage> errors = schema.validate(node);
            if (errors.isEmpty()) {
                return LlmOutputValidatorPort.ValidationResult.valid();
            }
            String errorMsg = errors.stream()
                    .map(ValidationMessage::getMessage)
                    .collect(Collectors.joining("; "));
            return LlmOutputValidatorPort.ValidationResult.invalid(errorMsg);
        } catch (Exception e) {
            return LlmOutputValidatorPort.ValidationResult.invalid("JSON parse error: " + e.getMessage());
        }
    }
}

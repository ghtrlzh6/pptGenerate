-- V6__condensation_template.sql
-- Insert CONDENSATION prompt template for RAG content enrichment

INSERT INTO prompt_template (
    template_id, template_name, gen_type, prompt_strategy, language,
    system_template, user_template, few_shot_examples, template_variables, is_active, version
) VALUES (
    UUID(),
    'condensation_single_zh',
    'CONDENSATION',
    'SINGLE',
    'ZH',
    '你是 PPT 内容撰写专家。请严格按照指定 JSON 格式输出，不含任何额外解释文字。',
    '你是 PPT 内容撰写专家。请根据以下检索到的参考资料，为 PPT 单页提炼精炼的扩展内容。\n\n【PPT 页面信息】\n标题：${pageHeadline}\n关键要点（需逐一扩写）：\n${keyPointsList}\n目标受众：${targetAudience}\n\n【参考资料（已按相关性降序排列，共 ${chunkCount} 条）】\n${retrievedChunks}\n\n【输出要求】\n1. 逐一扩写每个要点，每个要点扩展为 2-3 句话，引入参考资料中的具体数据、案例或权威来源\n2. 扩写内容须与参考资料保持事实一致，不可无中生有\n3. 总字数控制在 200-350 字\n4. 如参考资料与要点无关，可基于通识知识扩写，但不得标注来源\n5. 输出合法 JSON，格式如下：\n\n{\n  "enrichedText": "完整扩写文本（段落形式，各要点自然衔接）",\n  "keyPointsEnriched": [\n    { "original": "原始要点1", "expanded": "扩写后的2-3句话" }\n  ],\n  "citations": [\n    { "index": 1, "source": "来源文件名或URL片段", "chunkId": "chunk-uuid", "relevance": "high" }\n  ]\n}',
    NULL,
    '[{"name":"pageHeadline","required":true},{"name":"keyPointsList","required":true},{"name":"targetAudience","required":false},{"name":"chunkCount","required":true},{"name":"retrievedChunks","required":true}]',
    1,
    1
);

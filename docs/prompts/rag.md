# Prompt 策略 — RAG 检索辅助 & LLM Judge

> 导航：[READ-AI.md](../../READ-AI.md) | [outline.md](./outline.md)
>
> 本文件包含 RAG 流水线中使用的所有 Prompt 模板，均为 FreeMarker 格式，存于 DB `prompt_template` 表。

---

## 1. 查询改写 Prompt（`query_rewriting.ftl`）

**用途**：`MULTI_QUERY` 策略中，根据页面标题生成多个语义不同的检索查询，提升检索召回率。

**调用时机**：`QueryRewritingService`，在内容补全流水线的第1步执行。

```
你是信息检索专家。针对以下 PPT 页面，生成 ${queryCount} 个语义不同但主题相关的检索查询，
用于从知识库中检索该页面所需的支撑内容。

【页面信息】
标题：${pageHeadline}
关键要点：${keyPoints}
目标受众：${targetAudience}

【生成要求】
1. 每个查询从不同角度切入，角度参考：数据统计、典型案例、技术原理、行业对比、发展趋势
2. 每个查询 10-25 字，不含问号，使用陈述式表达
3. 查询之间语义差异明显，避免同义重复
4. 仅输出 JSON 数组，不含任何解释

【输出示例】
["AI影像诊断系统准确率对比数据", "FDA批准AI医疗设备数量增长趋势", "深度学习在放射科诊断应用案例"]
```

**变量说明：**

| 变量 | 类型 | 说明 |
|------|------|------|
| `queryCount` | Int | 生成查询数量，MULTI_QUERY策略默认3，最多5 |
| `pageHeadline` | String | 页面标题 |
| `keyPoints` | String | 要点列表，JSON数组转为逗号分隔字符串 |
| `targetAudience` | String | 目标受众 |

---

## 2. HyDE 假设文档 Prompt（`hyde_generation.ftl`）

**用途**：`HYDE`（Hypothetical Document Embeddings）策略，生成"理想答案段落"后 Embedding，代替原始查询进行相似度检索，提升语义匹配精度。

**调用时机**：`MilvusRetrievalAdapter`，在 HYDE 策略分支中执行。

```
请为以下 PPT 页面撰写一段理想的参考资料段落（150-200字）。
该段落应是该页面若检索到最优质来源时会呈现的内容：包含具体数据、权威案例或核心原理，语言专业、信息密度高。

【页面信息】
标题：${pageHeadline}
关键要点：${keyPoints}

【注意】
- 直接输出段落文本，不含标题、序号或任何说明文字
- 内容应尽量具体，避免泛泛而谈
- 语言风格：专业报告/学术摘要风格
```

---

## 3. 内容浓缩 Prompt（`content_condensation.ftl`）

**用途**：RAG 检索后，将 top-K 个 chunk 浓缩为单页 PPT 精炼内容，并标注引用来源。

**调用时机**：`ContentCondensationService`，流水线第5步，每页独立调用。

```
你是 PPT 内容撰写专家。请根据以下检索到的参考资料，为 PPT 单页提炼精炼的扩展内容。

【PPT 页面信息】
标题：${pageHeadline}
关键要点（需逐一扩写）：
${keyPointsList}
目标受众：${targetAudience}

【参考资料（已按相关性降序排列，共 ${chunkCount} 条）】
${retrievedChunks}

【输出要求】
1. 逐一扩写每个要点，每个要点扩展为 2-3 句话，引入参考资料中的具体数据、案例或权威来源
2. 扩写内容须与参考资料保持事实一致，不可无中生有
3. 总字数控制在 200-350 字
4. 如参考资料与要点无关，可基于通识知识扩写，但不得标注来源
5. 输出合法 JSON，格式如下：

{
  "enrichedText": "完整扩写文本（段落形式，各要点自然衔接）",
  "keyPointsEnriched": [
    { "original": "原始要点1", "expanded": "扩写后的2-3句话" }
  ],
  "citations": [
    { "index": 1, "source": "来源文件名或URL片段", "chunkId": "chunk-uuid", "relevance": "high" }
  ]
}
```

**变量说明：**

| 变量 | 类型 | 说明 |
|------|------|------|
| `pageHeadline` | String | 页面标题 |
| `keyPointsList` | String | 要点编号列表，如 "1. 要点A\n2. 要点B" |
| `targetAudience` | String | 目标受众 |
| `chunkCount` | Int | 检索到的chunk数量 |
| `retrievedChunks` | String | 格式化的chunks文本，如 "[来源1] 文件名\n内容...\n\n[来源2]..." |

---

## 4. LLM Judge — 事实准确性（`judge_factual_accuracy.ftl`）

**用途**：`FactualAccuracyScorer`，评估页面扩写内容与引用来源的事实一致性。

**调用时机**：评估流水线，页面级评分，并行执行。

```
你是严格的事实核查专家。请评估以下 PPT 页面内容与参考来源的事实一致性。

【PPT 页面扩写内容】
${enrichedText}

【引用的参考来源原文】
${sourceCitations}

【评分标准（0-100分）】
- 90-100：所有数据、案例与来源完全吻合，无事实错误
- 70-89：存在少量细节偏差（如四舍五入、省略修饰语），无重大错误
- 50-69：存在可察觉的事实错误，但不影响核心论点
- 30-49：存在明显事实错误，影响可信度
- 0-29：存在严重错误（数据捏造、张冠李戴等）

【输出要求】
仅输出合法 JSON，不含任何解释文字：
{
  "score": 85,
  "issues": [
    "第2段引用市场规模数据与来源有出入：内容称'2030年达2000亿'，来源原文为'1880亿'"
  ],
  "explanation": "整体事实准确，1处数字偏差，建议修正"
}
```

---

## 5. LLM Judge — 叙事流畅度（`judge_narrative_flow.ftl`）

**用途**：`NarrativeFlowScorer`，从整体叙事角度评估大纲的逻辑流畅性。

**调用时机**：评估流水线，大纲级评分（整体执行一次）。

```
你是 PPT 演示设计专家。请评估以下大纲的整体叙事流畅度与逻辑结构。

【大纲结构（JSON格式）】
${outlineStructure}

【评分维度（各占33分）】
1. 逻辑递进性（33分）：各章节是否有清晰的因果、时间或层次递进关系，是否有开篇→展开→结论的完整弧度
2. 过渡自然性（33分）：相邻章节之间内容的衔接是否流畅，是否存在主题突变或断层
3. 叙事完整性（34分）：是否完整覆盖主题的核心维度，有无明显遗漏或冗余

【输出要求】
仅输出合法 JSON：
{
  "score": 78,
  "dimensionScores": {
    "logicalProgression": 28,
    "transition": 22,
    "completeness": 28
  },
  "strengths": ["章节递进逻辑清晰，从现状到挑战到对策结构合理"],
  "weaknesses": ["第3章到第4章过渡突兀，缺少承上启下的衔接"],
  "suggestion": "在第3章最后一页增加'现有挑战引出下一章解决方案'的过渡页"
}
```

---

## 6. Prompt 模板存储约定

所有模板存储在 `prompt_template` 表，通过 FreeMarker 渲染变量。Redis 缓存 Key：

```
prompt:template:{gen_type}:{prompt_strategy}:{language}
```

示例：
- `prompt:template:OUTLINE:COT:ZH` → COT策略中文大纲生成模板
- `prompt:template:CONTENT:CONDENSATION:ZH` → 内容浓缩模板
- `prompt:template:EVAL:FACTUAL_ACCURACY:ZH` → 事实准确性Judge模板

TTL：10分钟（模板更新后 Redis 自动过期刷新）。

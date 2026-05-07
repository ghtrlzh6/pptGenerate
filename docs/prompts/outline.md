# Prompt 策略 — 大纲生成

> 导航：[READ-AI.md](../../READ-AI.md) | [rag.md](./rag.md)
>
> **关联文件**：Prompt 模板存于 DB `prompt_template` 表，通过 FreeMarker 渲染，Redis 缓存 10 分钟。LLM 输出需通过 JSON Schema 校验，失败最多重试 2 次。

---

## 1. 策略总览

| 策略 | 核心思路 | 适用场景 | DB key |
|------|----------|----------|--------|
| `COT` | System Prompt 显式拆解5步推理链，强制模型逐步思考 | 复杂主题，需逻辑严密的大纲 | `outline_cot_zh` |
| `FEW_SHOT` | 提供2个高质量领域示例，激活模式匹配 | 垂直领域，有成熟大纲范式 | `outline_few_shot_zh` |
| `COT_FEW_SHOT` | 示例中嵌入推理注释，兼具两者优势 | 高质量要求，首选策略 | `outline_cot_few_shot_zh` |

---

## 2. COT 策略（`outline_cot_system_zh.ftl`）

### System Prompt

```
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
```

### User Prompt（`outline_cot_user_zh.ftl`）

```
请为以下主题生成 PPT 大纲：

主题：${sourceText}
目标受众：${targetAudience}
目标页数：约 ${targetPageCount} 页
语言：中文

请直接输出 JSON，不要包含任何额外文字或 markdown 代码块标记。
```

---

## 3. Few-Shot 策略（`outline_few_shot_system_zh.ftl`）

### System Prompt

```
你是一位资深 PPT 叙事设计专家。请参考以下示例的风格和结构，为用户的主题生成 PPT 大纲。

【输出格式要求】
- 必须严格输出合法 JSON，禁止输出任何解释性文字
- 章节数：3-10，每章页数：1-8，每页要点：1-6 条，每条要点≤30字

【示例 1】
输入：碳中和政策对企业的影响，目标受众：企业 CFO，目标页数：12
输出：
{
  "chapters": [
    {
      "order": 1, "title": "碳中和政策背景", "speakerNotes": "政策驱动力与时间表分析",
      "pages": [
        {
          "order": 1, "headline": "全球碳中和时间表",
          "keyPoints": [
            "《巴黎协定》明确2050年净零排放目标",
            "中国2060年碳中和承诺，2030年碳达峰",
            "欧盟碳边境调节机制(CBAM)2026年全面实施"
          ]
        },
        {
          "order": 2, "headline": "政策传导路径",
          "keyPoints": [
            "全国碳市场配额覆盖8大高碳行业",
            "绿色金融监管：ESG披露强制要求",
            "供应链碳足迹强制审计趋势"
          ]
        }
      ]
    },
    {
      "order": 2, "title": "企业财务影响量化", "speakerNotes": "核心财务冲击数据呈现",
      "pages": [
        {
          "order": 1, "headline": "碳成本直接冲击",
          "keyPoints": [
            "碳配额价格预测：2030年达200元/吨",
            "高碳行业利润率平均压缩3-8个百分点",
            "CBAM对钢铁/铝等出口企业额外增加15%税负"
          ]
        }
      ]
    }
  ]
}

【示例 2】
输入：供应链数字化转型，目标受众：制造业 CTO，目标页数：10
输出：
{
  "chapters": [
    {
      "order": 1, "title": "数字化转型现状", "speakerNotes": "行业调研数据佐证转型紧迫性",
      "pages": [
        {
          "order": 1, "headline": "全球供应链数字化成熟度",
          "keyPoints": [
            "Gartner调研：仅21%企业供应链达"预测级"成熟度",
            "中国制造业数字化投入年均增长28%（2021-2024）",
            "头部与尾部企业交货周期效率差距扩至3倍"
          ]
        }
      ]
    },
    {
      "order": 2, "title": "核心数字化技术路径", "speakerNotes": "三大技术支柱详解",
      "pages": [
        {
          "order": 1, "headline": "工业IoT实时感知",
          "keyPoints": [
            "传感器+边缘计算实现毫秒级异常预警",
            "设备OEE（综合效率）平均提升12-18%",
            "实施成本：百万级产线改造ROI 18个月内回收"
          ]
        }
      ]
    }
  ]
}
```

### User Prompt（`outline_few_shot_user_zh.ftl`）

```
请参考以上示例风格，为以下主题生成 PPT 大纲：

主题：${sourceText}
目标受众：${targetAudience}
目标页数：约 ${targetPageCount} 页

仅输出 JSON，不含任何解释或代码块标记。
```

---

## 4. COT + Few-Shot 策略（`outline_cot_few_shot_system_zh.ftl`）

在 Few-Shot 示例中嵌入推理注释，兼具两者优势。System Prompt 在 Few-Shot 的基础上，为每个示例增加推理过程注释：

```
【示例（含推理过程）】
输入：人工智能在医疗领域的应用，目标受众：医院管理层，目标页数：15

// 推理过程（仅供参考，不输出）：
// Step1: 主题域=医疗AI，核心议题=技术落地价值与实施风险，受众=决策者关注ROI与合规
// Step2: 叙事主线=背景→核心技术→三大场景→实施挑战→战略建议（总分总结构）
// Step3-4: 每章3页，第一页数据概览，第二页技术原理，第三页案例佐证
// Step5: 开篇用市场规模锚定价值，结尾用路线图收束行动

输出：
{
  "chapters": [
    {
      "order": 1, "title": "AI医疗市场全景", "speakerNotes": "用数据建立受众共识",
      "pages": [
        {
          "order": 1, "headline": "千亿赛道已经到来",
          "keyPoints": [
            "2024年全球AI医疗市场规模达458亿美元",
            "预计2030年突破1880亿美元，CAGR达26%",
            "中国AI医疗政策：卫健委发布30+专项支持文件"
          ]
        }
      ]
    }
  ]
}
```

---

## 5. JSON Schema 校验规则

LLM 输出须通过以下 JSON Schema 校验（通过 LangChain4j AiServices 自动反序列化，失败重试2次后记录错误）：

```json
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
```

**校验失败处理逻辑：**
1. 首次失败：在 User Prompt 末尾追加 `"你的上次输出不是合法JSON，请直接输出JSON，不要有任何前缀或后缀"` 后重试
2. 二次失败：换行清洗（去除```json前缀）后再次尝试解析
3. 三次失败：标记 `async_job.status = FAILED`，记录原始响应到 `generation_history.raw_response`

---

## 6. 高级 Prompt 工程范式（Harness Engineering）

> 以上 §2-4 是"单次调用"范式，适合主题输入（TOPIC）的简单场景。  
> 以下范式解决三类核心问题：**长文档超出上下文窗口**、**多次调用间缺乏记忆**、**输出质量无法自校正**。  
> 这些范式相互正交，可以组合使用。

---

### 6.1 两阶段分批生成（Skeleton-then-Fill）

**问题**：一次生成全部章节+页面+要点，Prompt 过长，模型后半部分质量下降。  
**思路**：先生成轻量骨架（章节标题），再按章节并行填充页面详情，每次调用的上下文量控制在合理范围。

```
阶段一（骨架）：sourceText → [chapterTitle × N]          ← 1次调用，输出极简JSON
阶段二（填充）：chapterTitle + 全局骨架摘要 → [pages]    ← N次并行调用，每次只处理1章
```

**阶段一 System Prompt（`outline_skeleton_system_zh.ftl`）：**
```
你是 PPT 叙事架构专家。请仅生成大纲的章节骨架（不需要页面内容），用于后续逐章细化。

【输出要求】
- 3-7 个章节，每章只需 title 和 speakerNotes
- 章节顺序须体现完整叙事弧度（开篇→展开→结论）
- 直接输出 JSON，不含任何解释

【输出格式】
{"chapters":[{"order":1,"title":"章节标题","speakerNotes":"本章核心论点（≤30字）"}]}
```

**阶段一 User Prompt（`outline_skeleton_user_zh.ftl`）：**
```
主题：${sourceText}
目标受众：${targetAudience}
总页数目标：约 ${targetPageCount} 页（每章约 ${pagesPerChapter} 页）

请生成章节骨架 JSON。
```

**阶段二 System Prompt（`outline_fill_chapter_system_zh.ftl`）：**
```
你是 PPT 页面内容专家。请为指定章节填充详细的页面和要点。

【全局大纲上下文（短期记忆）】
${skeletonSummary}

【当前任务】
为第 ${chapterOrder} 章「${chapterTitle}」填充页面内容。
- 本章在整体叙事中的角色：${speakerNotes}
- 本章应包含约 ${pagesInChapter} 页
- 前序章节已覆盖的论点（避免重复）：${previousChaptersCovered}

【输出格式】
{"pages":[{"order":1,"headline":"页面标题（≤15字）","keyPoints":["要点1","要点2"]}]}

直接输出 JSON，不含解释。
```

**实现说明（`OutlineGenerationDomainService.java`）：**
```
1. 调用阶段一：生成 skeletonJson（含N个chapter的title+speakerNotes）
2. 构建 skeletonSummary（章节列表摘要字符串，用于短期记忆注入）
3. CompletableFuture 并行调用阶段二，每章独立调用
   - 变量 previousChaptersCovered = 前 chapterOrder-1 章的 headline 列表拼接
4. 聚合结果，合并为完整大纲
5. 整体通过 JSON Schema 校验
```

**适用条件**：`targetPageCount > 12` 或 `sourceType = DOCUMENT` 时自动切换此模式。

---

### 6.2 短期记忆——跨章节上下文注入

**问题**：并行生成各章时，章节之间概念重复、过渡断裂，缺乏叙事连贯性。  
**思路**：在每章的 Prompt 中注入"已生成内容摘要"作为短期记忆（Session Memory），使模型感知全局已完成的内容。

**短期记忆结构（`OutlineShortTermMemory`，存于 Redis，TTL = 任务生命周期）：**

```
Redis Key: session:{jobId}:short_term_memory
Value (JSON):
{
  "topic": "人工智能在医疗领域的应用",
  "targetAudience": "医院管理层",
  "narrativeArc": "背景→技术→场景→挑战→战略",
  "completedChapters": [
    {
      "order": 1,
      "title": "AI医疗市场全景",
      "keyConceptsCovered": ["市场规模","政策背景","三大应用方向"]
    },
    {
      "order": 2,
      "title": "核心AI技术解析",
      "keyConceptsCovered": ["深度学习","自然语言处理","计算机视觉"]
    }
  ],
  "pendingChapters": [3,4,5]
}
```

**注入方式**：阶段二 Prompt 中的 `${previousChaptersCovered}` 变量从此 Redis Key 读取并渲染：

```
前序章节已覆盖的论点（避免重复）：
- 第1章：市场规模、政策背景、三大应用方向
- 第2章：深度学习原理、NLP技术、计算机视觉

请确保本章内容与以上内容不重叠，并在逻辑上自然衔接第2章。
```

**更新时机**：每个章节的阶段二调用成功后，立即将本章 `keyConceptsCovered` 写入短期记忆。

---

### 6.3 长期记忆——领域 Skill 库

**问题**：同一领域的 PPT 反复生成，好的结构模式无法复用；Few-Shot 示例是静态的，不随使用积累改进。  
**思路**：将高分大纲（评估分 ≥ 85）的章节结构提炼为"领域 Skill"，存入长期记忆库，在后续同领域生成时动态检索注入。

**长期记忆存储（`domain_skill` 表，补充到 `llm-history.sql`）：**

```sql
-- 领域技能表：存储从高分大纲中提炼的可复用章节结构
CREATE TABLE domain_skill (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    skill_id        CHAR(36)    NOT NULL,
    domain_tag      VARCHAR(100) NOT NULL COMMENT '领域标签，如 AI_HEALTHCARE / CARBON_NEUTRAL',
    skill_type      VARCHAR(50)  NOT NULL COMMENT 'CHAPTER_STRUCTURE | NARRATIVE_ARC | KEY_POINT_PATTERN',
    description     VARCHAR(500) NOT NULL COMMENT '技能描述（用于语义检索）',
    skill_content   JSON        NOT NULL COMMENT '技能内容（章节结构示例）',
    source_score    DECIMAL(5,2) DEFAULT NULL COMMENT '来源大纲的评估分',
    use_count       INT         NOT NULL DEFAULT 0,
    created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_skill_id (skill_id),
    KEY idx_domain_tag (domain_tag),
    KEY idx_skill_type (skill_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='领域 Skill 长期记忆库（从高分大纲提炼）';
```

**Skill 检索 Prompt（`skill_retrieval_user.ftl`）：**

```
请判断以下主题属于哪个领域，并从候选 Skill 中选出最相关的1-2个章节结构模式作为参考。

主题：${sourceText}
目标受众：${targetAudience}

【候选 Skill（按相关性排序）】
${retrievedSkills}

【输出格式】
{
  "selectedSkillIds": ["skill-uuid-1"],
  "adaptationNotes": "本次生成需在技能基础上调整：将第2章聚焦点从政策转为技术"
}
```

**触发时机**：
1. `EvaluationOrchestrator` 评分完成后，若 `overallScore ≥ 85`，自动提炼 Skill 并写入 `domain_skill`
2. 生成大纲前，用 Milvus 对 `description` 字段做语义检索（embed(sourceText)），取 top-2 Skill 注入 Prompt

---

### 6.4 长文档 Map-Reduce 摘要（DOCUMENT 源类型专用）

**问题**：`sourceType=DOCUMENT` 时，原始文档可能超过 LLM 上下文窗口（如 50000 字），无法直接输入。  
**思路**：Map-Reduce 两阶段压缩——先并行提炼每个 chunk 的主题要点（Map），再汇总生成大纲骨架（Reduce）。

```
文档分块（已有 RecursiveCharacterTextSplitter）
  ↓ 并行（每 chunk 独立调用）
Map Prompt：提炼本 chunk 的核心论点（3-5 句话摘要）
  ↓ 汇总所有 chunk 摘要
Reduce Prompt：基于摘要集合生成完整大纲骨架
  ↓
阶段二（同 §6.1）：按章节填充详情
```

**Map Prompt（`doc_chunk_summary_user.ftl`）：**

```
请阅读以下文档片段，提炼其中的核心论点和关键数据（3-5 句话），用于后续生成 PPT 大纲。

【文档片段 ${chunkIndex}/${totalChunks}】
${chunkText}

【提炼要求】
- 只保留可直接用作 PPT 要点的具体信息（数据、结论、案例）
- 忽略过渡语、背景铺垫等非核心内容
- 输出 JSON：{"summary":"3-5句摘要","keyFacts":["事实1","事实2"]}
```

**Reduce Prompt（`doc_reduce_skeleton_user.ftl`）：**

```
以下是一份长文档的分段摘要集合，请基于这些摘要为用户生成 PPT 大纲骨架。

主题（文档主旨）：${inferredTopic}
目标受众：${targetAudience}
总页数目标：约 ${targetPageCount} 页

【文档摘要集合（共 ${chunkCount} 段）】
${allChunkSummaries}

请识别文档的核心论点结构，生成章节骨架 JSON（格式同阶段一，仅含 chapter title + speakerNotes）。
```

**实现说明（`DocumentOutlineGenerationService.java`）：**
```
1. 若 document.charCount > 8000（约 4000 token），进入 Map-Reduce 模式
2. Map 阶段：chunks 并行调用（最多 10 个并发），每 chunk 返回 summary + keyFacts
3. 构建 allChunkSummaries 字符串（每段摘要 ≤ 200 字，总长控制在 4000 字内）
4. Reduce 阶段：单次调用生成骨架
5. 骨架写入短期记忆，进入阶段二并行填充
```

---

### 6.5 自我批判与反思循环（Self-Critique Loop）

**问题**：LLM 首次输出的大纲可能存在逻辑漏洞、内容重叠、受众不匹配等问题，单次校验只能检查格式。  
**思路**：引入 Critic 角色在大纲生成后执行结构性批判，若发现严重问题则触发针对性修复（最多1轮反思）。

**Critic Prompt（`outline_critic_user.ftl`）：**

```
你是严格的 PPT 大纲评审专家。请对以下大纲进行结构性批判（不是内容评分，而是识别需要修复的问题）。

【待评审大纲】
${outlineJson}

【评审维度】
1. 叙事逻辑：章节顺序是否有清晰的因果/时间/层次递进？是否有"总-分-总"或"问题-方案"结构？
2. 内容重叠：不同页面/章节是否有实质性内容重复？
3. 受众匹配：要点表达是否符合「${targetAudience}」的认知层次和关注点？
4. 信息密度：是否有过于空洞（缺乏具体数据/案例）的要点？

【输出格式】
{
  "passReview": true/false,
  "severity": "NONE|MINOR|MAJOR",
  "issues": [
    {
      "type": "OVERLAP|LOGIC_GAP|AUDIENCE_MISMATCH|LOW_DENSITY",
      "location": "第2章第3页",
      "description": "与第1章第2页内容重叠：均在讲市场规模",
      "suggestion": "将第2章第3页改为聚焦技术壁垒分析"
    }
  ]
}
```

**修复 Prompt（`outline_fix_user.ftl`）：**

```
请根据以下评审意见，对大纲进行针对性修复。

【原始大纲】
${originalOutlineJson}

【需修复的问题】
${issuesList}

【修复要求】
- 只修改有问题的章节/页面，保持其余内容不变
- 每个修复须直接解决对应问题
- 直接输出完整修复后的大纲 JSON（格式不变）
```

**实现逻辑（`OutlineGenerationDomainService.java` 中的 `withSelfCritique` 装饰方法）：**

```
generateOutline(input)
  → outline = 生成大纲（§6.1两阶段 或 单次调用）
  → criticResult = callCritic(outline, targetAudience)
  → if criticResult.severity == "MAJOR":
      fixedOutline = callFix(outline, criticResult.issues)
      validate(fixedOutline)           // JSON Schema 校验
      persist(fixedOutline, retry=true) // generation_history 记录 retry_count
    else:
      persist(outline)
  → return finalOutline
```

**触发条件**：仅在 `promptStrategy = COT_FEW_SHOT`（最高质量要求）且 `targetPageCount ≥ 10` 时启用，避免额外延迟影响简单场景。

---

### 6.6 范式选择矩阵

| 场景 | 推荐范式组合 |
|------|------------|
| 简短主题（≤200字），目标页≤10 | §2 COT 单次调用 |
| 复杂主题，目标页 12-20 | §6.1 两阶段 + §6.2 短期记忆 |
| 长文档（>8000字）输入 | §6.4 Map-Reduce + §6.1 两阶段 |
| 高质量要求（研究/商业汇报） | §6.1 + §6.2 + §6.5 自我批判 |
| 垂直领域（有历史数据积累） | §6.3 Skill 检索 + §2/4 策略 |
| 最高质量（全部开启） | §6.4 → §6.1 → §6.2 → §6.3 → §6.5 |

**实现位置**：`OutlineGenerationDomainService.java` 根据 `GenerationMode`（枚举：`SIMPLE / STAGED / DOCUMENT / PREMIUM`）路由到不同的调用链。`GenerationMode` 由 `OutlineApplicationService` 根据 `sourceType`、`targetPageCount`、`promptStrategy` 自动推断，也可由用户在 Request Body 中显式指定。

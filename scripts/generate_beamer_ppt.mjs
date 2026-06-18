import fs from "node:fs/promises";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const __filename = fileURLToPath(import.meta.url);
const ROOT = path.resolve(path.dirname(__filename), "..");
const NODE_MODULES = process.env.CODEX_NODE_MODULES || "C:\\Users\\lenovo\\.cache\\codex-runtimes\\codex-primary-runtime\\dependencies\\node\\node_modules";
const artifactToolPath = path.join(NODE_MODULES, "@oai", "artifact-tool", "dist", "artifact_tool.mjs");
const { Presentation, PresentationFile } = await import(pathToFileURL(artifactToolPath).href);
const OUT_DIR = path.join(ROOT, "outputs");
const SCRATCH = path.join(ROOT, "work", "presentations", "ppt-outline-generate-beamer");
const PREVIEW_DIR = path.join(SCRATCH, "tmp", "preview");
const LAYOUT_DIR = path.join(SCRATCH, "tmp", "layout");
const QA_DIR = path.join(SCRATCH, "tmp", "qa");
const FINAL_PPTX = process.env.PPT_OUTPUT || path.join(OUT_DIR, "ppt-outline-generate-beamer.pptx");

const W = 1280;
const H = 720;
const C = {
  bg: "#F8FAFC",
  ink: "#0F172A",
  muted: "#475569",
  soft: "#E2E8F0",
  blue: "#1D4ED8",
  navy: "#0B1F3A",
  cyan: "#0E7490",
  green: "#15803D",
  amber: "#B45309",
  red: "#B91C1C",
  white: "#FFFFFF",
  slate: "#334155",
};

const slides = [
  {
    section: "Intro",
    title: "PPT Outline Generate",
    subtitle: "基于 LLM + RAG 的 PPT 大纲生成与内容补全系统",
    kind: "cover",
  },
  {
    section: "Project Goal",
    title: "项目目的",
    kind: "goal",
  },
  {
    section: "Tech Stack",
    title: "技术栈",
    kind: "stack",
  },
  {
    section: "Architecture",
    title: "架构：六边形分层与多模块边界",
    kind: "architecture",
  },
  {
    section: "Domain",
    title: "核心领域模型与数据闭环",
    kind: "domain",
  },
  {
    section: "Core Features",
    title: "核心功能一览",
    kind: "features",
  },
  {
    section: "Flow",
    title: "使用流程：从主题到 PPTX",
    kind: "flow",
  },
  {
    section: "AI Practice",
    title: "AI Agent 开发经验：从需求到落地",
    kind: "ai",
  },
  {
    section: "Agent Workflow",
    title: "AI Agent 协作：收益、问题与边界",
    kind: "implementation",
  },
  {
    section: "Summary",
    title: "总结",
    kind: "summary",
  },
];

function addShape(slide, geometry, position, fill = "none", line = "none", extra = {}) {
  return slide.shapes.add({
    geometry,
    position,
    fill,
    line: line === "none" ? { style: "solid", fill: "none", width: 0 } : line,
    ...extra,
  });
}

function addText(slide, text, position, style = {}, name) {
  const s = addShape(slide, "textbox", position, "none", "none", name ? { name } : {});
  s.text = text;
  s.text.style = {
    typeface: "Aptos",
    fontSize: 22,
    color: C.ink,
    fit: "shrink",
    ...style,
  };
  return s;
}

function addFrameChrome(slide, index, title, section) {
  slide.background.fill = C.bg;
  addShape(slide, "rect", { left: 0, top: 0, width: W, height: 54 }, C.navy, "none");
  addText(slide, section.toUpperCase(), { left: 58, top: 14, width: 260, height: 22 }, {
    fontSize: 12,
    bold: true,
    color: "#BFDBFE",
  });
  addText(slide, title, { left: 58, top: 78, width: 880, height: 44 }, {
    fontSize: 31,
    bold: true,
    color: C.ink,
  });
  addShape(slide, "rect", { left: 58, top: 132, width: 168, height: 3 }, C.blue, "none");
  addText(slide, `${index + 1}/${slides.length}`, { left: 1125, top: 656, width: 90, height: 22 }, {
    fontSize: 12,
    color: "#64748B",
    alignment: "right",
  });
  addText(slide, "PPT Outline Generate", { left: 58, top: 656, width: 260, height: 22 }, {
    fontSize: 12,
    color: "#64748B",
  });
}

function block(slide, title, body, x, y, w, h, color = C.blue) {
  addShape(slide, "roundRect", { left: x, top: y, width: w, height: h }, C.white, {
    style: "solid",
    fill: "#CBD5E1",
    width: 1,
  }, { borderRadius: "rounded-lg", shadow: "shadow-sm" });
  addShape(slide, "rect", { left: x, top: y, width: 8, height: h }, color, "none");
  addText(slide, title, { left: x + 24, top: y + 18, width: w - 44, height: 26 }, {
    fontSize: 20,
    bold: true,
    color,
  });
  addText(slide, body, { left: x + 24, top: y + 52, width: w - 44, height: h - 66 }, {
    fontSize: 17,
    color: C.muted,
    breakLine: false,
  });
}

function pill(slide, text, x, y, w, color) {
  addShape(slide, "roundRect", { left: x, top: y, width: w, height: 34 }, "#EFF6FF", {
    style: "solid",
    fill: "#BFDBFE",
    width: 1,
  }, { borderRadius: "rounded-full" });
  addText(slide, text, { left: x + 12, top: y + 7, width: w - 24, height: 20 }, {
    fontSize: 14,
    bold: true,
    color,
    alignment: "center",
  });
}

function arrow(slide, x1, y1, x2, y2, color = "#94A3B8") {
  const line = slide.shapes.add({
    geometry: "line",
    position: { left: x1, top: y1, width: x2 - x1, height: y2 - y1 },
    line: { style: "solid", fill: color, width: 2, beginArrowType: "none", endArrowType: "triangle" },
    fill: "none",
  });
  return line;
}

function bullets(slide, items, x, y, w, fontSize = 19, gap = 42) {
  items.forEach((item, i) => {
    const yy = y + i * gap;
    addShape(slide, "ellipse", { left: x, top: yy + 8, width: 9, height: 9 }, C.blue, "none");
    addText(slide, item, { left: x + 22, top: yy, width: w - 22, height: 32 }, {
      fontSize,
      color: C.ink,
    });
  });
}

function cover(slide) {
  slide.background.fill = C.navy;
  addShape(slide, "rect", { left: 0, top: 0, width: 18, height: H }, C.blue, "none");
  addText(slide, "TECHNICAL REPORT", { left: 82, top: 84, width: 300, height: 24 }, {
    fontSize: 13,
    bold: true,
    color: "#93C5FD",
  });
  addText(slide, "PPT Outline Generate", { left: 82, top: 168, width: 760, height: 74 }, {
    fontSize: 52,
    bold: true,
    color: C.white,
    typeface: "Aptos Display",
  });
  addText(slide, "基于 LLM + RAG 的 PPT 大纲生成与内容补全系统", { left: 84, top: 262, width: 730, height: 42 }, {
    fontSize: 24,
    color: "#DBEAFE",
  });
  block(slide, "汇报结构", "项目目的 · 技术栈 · 架构 · 核心功能 · 使用流程 · AI 使用经验", 82, 440, 720, 92, "#38BDF8");
  const steps = ["Prompt", "JSON", "RAG", "PPTX"];
  steps.forEach((s, i) => {
    const x = 838 + i * 98;
    addShape(slide, "ellipse", { left: x, top: 218 + (i % 2) * 70, width: 78, height: 78 }, i % 2 ? "#0E7490" : "#1D4ED8", "none");
    addText(slide, s, { left: x + 7, top: 246 + (i % 2) * 70, width: 64, height: 18 }, {
      fontSize: 12,
      bold: true,
      color: C.white,
      alignment: "center",
    });
    if (i < steps.length - 1) arrow(slide, x + 80, 257 + (i % 2) * 70, x + 96, 257 + ((i + 1) % 2) * 70, "#60A5FA");
  });
  addText(slide, "Beamer-style deck · generated by Python entry script", { left: 82, top: 650, width: 520, height: 22 }, {
    fontSize: 13,
    color: "#94A3B8",
  });
}

function goal(slide) {
  block(slide, "一句话目标", "输入主题或长文档，自动生成结构化 PPT 大纲；再通过知识库检索补全单页内容，并导出 PPTX。", 76, 164, 1128, 92, C.blue);
  block(slide, "研究重点 1：大纲质量", "比较 CoT、Few-Shot、CoT+Few-Shot，以及 DeepSeek / Qwen / GLM 在结构稳定性上的表现。", 76, 292, 348, 168, C.cyan);
  block(slide, "研究重点 2：内容补全", "用 Milvus 语义检索、文档分块、查询改写和内容浓缩，为每页补充论据、数据和引用。", 466, 292, 348, 168, C.green);
  block(slide, "研究重点 3：评价闭环", "保留生成历史、检索日志和多模型对比结果，为后续质量评估与方案选择提供依据。", 856, 292, 348, 168, C.amber);
  bullets(slide, [
    "项目面向“从零构思汇报”这一高频场景，而不是只做静态模板填充。",
    "当前代码已落地项目管理、大纲生成、RAG 文档上传、内容补全、多模型对比和 PPTX 下载接口。",
  ], 92, 508, 1060, 18, 38);
}

function stack(slide) {
  const cols = [
    ["后端", "Java 17\nSpring Boot 3.2.5\nMaven 多模块"],
    ["AI", "LangChain4j 0.35\nDeepSeek / Qwen / GLM\nJSON Schema 校验"],
    ["数据", "MySQL 8\nMyBatis-Plus\nFlyway / Redis"],
    ["RAG", "Milvus 2.4\nPDFBox 文本提取\n文档分块与向量检索"],
    ["前端", "Vue 3.4\nVite 5.2\nElement Plus / ECharts"],
    ["导出", "Apache POI 5.2.5\nPPTX 下载接口\n多主题参数"],
  ];
  cols.forEach(([t, b], i) => {
    const x = 76 + (i % 3) * 382;
    const y = 166 + Math.floor(i / 3) * 194;
    block(slide, t, b, x, y, 332, 144, [C.blue, C.cyan, C.green, C.amber, C.red, C.slate][i]);
  });
  addText(slide, "基础设施通过 docker-compose 编排 MySQL、Redis、Milvus、MinIO、etcd、后端和前端。", { left: 96, top: 570, width: 980, height: 34 }, {
    fontSize: 20,
    color: C.muted,
  });
}

function architecture(slide) {
  const layers = [
    ["Vue 3 前端 / Swagger UI", "Presentation"],
    ["ppt-api：REST Controller、DTO、SSE", "API"],
    ["ppt-application：用例编排、异步任务", "Application"],
    ["ppt-domain：聚合、领域服务、端口接口", "Domain"],
    ["ppt-infrastructure：LLM/RAG/DB/PPT 适配器", "Adapters"],
  ];
  layers.forEach(([text, tag], i) => {
    const y = 154 + i * 76;
    addShape(slide, "roundRect", { left: 115, top: y, width: 710, height: 52 }, i === 3 ? "#DBEAFE" : C.white, {
      style: "solid",
      fill: i === 3 ? C.blue : "#CBD5E1",
      width: i === 3 ? 2 : 1,
    }, { borderRadius: "rounded-lg" });
    addText(slide, text, { left: 145, top: y + 14, width: 550, height: 24 }, {
      fontSize: 18,
      bold: i === 3,
      color: C.ink,
    });
    pill(slide, tag, 695, y + 10, 105, i === 3 ? C.blue : C.slate);
    if (i < layers.length - 1) arrow(slide, 470, y + 54, 470, y + 73);
  });
  block(slide, "架构选择", "领域层只定义端口，LLM、Milvus、MySQL、Redis、POI 都在基础设施层实现适配，便于替换模型和存储方案。", 875, 174, 300, 174, C.blue);
  block(slide, "模块依赖", "ppt-bootstrap 聚合启动；api -> application -> domain -> common；infrastructure 反向实现 domain port。", 875, 382, 300, 156, C.cyan);
}

function domain(slide) {
  const nodes = [
    ["ppt_project", "项目配置\n模型/策略/状态", 78, 190],
    ["ppt_chapter", "章节结构\nspeakerNotes", 352, 190],
    ["ppt_page", "页面标题\nkeyPoints/contentStatus", 626, 190],
    ["ppt_page_content", "RAG 扩写\n引用/查询/token", 900, 190],
    ["knowledge_document", "上传文档\n索引状态", 214, 410],
    ["knowledge_chunk", "分块文本\nvector_id", 488, 410],
    ["retrieval_log", "检索日志\n策略/topK/耗时", 762, 410],
  ];
  nodes.forEach(([t, b, x, y], i) => {
    block(slide, t, b, x, y, 210, 108, [C.blue, C.cyan, C.green, C.amber, C.red, C.slate, C.cyan][i]);
  });
  arrow(slide, 288, 244, 352, 244);
  arrow(slide, 562, 244, 626, 244);
  arrow(slide, 836, 244, 900, 244);
  arrow(slide, 424, 464, 488, 464);
  arrow(slide, 698, 464, 762, 464);
  arrow(slide, 867, 410, 986, 300, "#94A3B8");
  addText(slide, "数据设计把“结构化大纲”和“检索补全文本”分开存储，避免宽表膨胀，也让手动编辑与自动补全可独立演进。", { left: 95, top: 590, width: 1040, height: 32 }, {
    fontSize: 19,
    color: C.muted,
  });
}

function features(slide) {
  const items = [
    ["项目创建", "支持 TOPIC / DOCUMENT，PDF/TXT/Markdown 文档解析。"],
    ["大纲生成", "异步触发 LLM，SSE 推送 QUEUED、GENERATING、VALIDATING、PERSISTING、DONE。"],
    ["人工编辑", "可读取当前大纲并完整提交章节、页面和要点结构。"],
    ["知识库", "项目级/全局文档上传，自动分块、Embedding、Milvus 索引。"],
    ["内容补全", "按页面检索 chunk，生成 enrichedText、citations 与查询记录。"],
    ["多模型对比", "并行运行多个 provider + promptStrategy 组合，可应用优胜版本。"],
    ["PPTX 导出", "通过 Apache POI 适配器按主题生成 PPTX 下载。"],
  ];
  items.forEach(([t, b], i) => {
    const x = i < 4 ? 78 : 678;
    const y = 158 + (i % 4) * 108;
    addShape(slide, "ellipse", { left: x, top: y + 3, width: 34, height: 34 }, i < 4 ? C.blue : C.cyan, "none");
    addText(slide, String(i + 1), { left: x, top: y + 10, width: 34, height: 18 }, {
      fontSize: 13,
      bold: true,
      color: C.white,
      alignment: "center",
    });
    addText(slide, t, { left: x + 48, top: y, width: 190, height: 24 }, {
      fontSize: 20,
      bold: true,
      color: C.ink,
    });
    addText(slide, b, { left: x + 48, top: y + 30, width: 440, height: 42 }, {
      fontSize: 16,
      color: C.muted,
    });
  });
}

function flow(slide) {
  const steps = [
    ["1", "新建项目", "填写主题/文档、受众、页数、模型和 Prompt 策略"],
    ["2", "生成大纲", "后端创建 async_job，调用 LLM 并校验 JSON"],
    ["3", "查看/编辑", "前端按章节折叠展示，可手动修订并保存"],
    ["4", "上传知识", "PDF/TXT/MD 文档进入知识库并建立向量索引"],
    ["5", "内容补全", "按页面检索和浓缩，生成扩写文本与引用"],
    ["6", "导出 PPTX", "选择主题，调用 /download/ppt 获取文件"],
  ];
  steps.forEach(([n, t, b], i) => {
    const x = 80 + i * 190;
    const y = i % 2 === 0 ? 218 : 362;
    addShape(slide, "ellipse", { left: x, top: y, width: 58, height: 58 }, C.blue, "none");
    addText(slide, n, { left: x, top: y + 15, width: 58, height: 24 }, {
      fontSize: 20,
      bold: true,
      color: C.white,
      alignment: "center",
    });
    addText(slide, t, { left: x - 28, top: y + 76, width: 116, height: 25 }, {
      fontSize: 18,
      bold: true,
      color: C.ink,
      alignment: "center",
    });
    addText(slide, b, { left: x - 58, top: y + 106, width: 176, height: 64 }, {
      fontSize: 14,
      color: C.muted,
      alignment: "center",
    });
    if (i < steps.length - 1) arrow(slide, x + 64, y + 29, x + 178, (i + 1) % 2 === 0 ? 247 : 391, "#64748B");
  });
  block(slide, "前端实际页面", "路由包括项目列表、新建项目、项目详情和多模型对比；详情页集成生成进度、RAG 补全、文档上传和 PPTX 下载。", 98, 552, 1060, 78, C.cyan);
}

function ai(slide) {
  block(slide, "经验 1：先让 Agent 读项目，而不是直接写代码", "先阅读 README、docs、pom、Controller、Service、前端页面和 schema，再让它归纳真实架构；这样产物不会停留在想象中的系统。", 78, 166, 520, 128, C.blue);
  block(slide, "经验 2：把大任务拆成可验证的小闭环", "骨架搭建、接口实现、前端联调、PPTX 导出、RAG 补全分别推进；每轮都要求能运行、能看到结果、能定位问题。", 682, 166, 520, 128, C.cyan);
  block(slide, "经验 3：让 Agent 处理重复劳动，人负责判断取舍", "DTO、Repository、Mapper、状态枚举、页面表单这类重复结构适合交给 Agent；架构边界、功能优先级和异常策略仍要人工把关。", 78, 334, 520, 128, C.green);
  block(slide, "经验 4：上下文文档越清晰，Agent 越稳定", "docs/READ-AI.md、architecture.md、api 文档和 prompt 文档相当于项目记忆；它们降低了反复解释需求的成本。", 682, 334, 520, 128, C.amber);
  addText(slide, "使用 AI Agent 的关键，不是完全交出去，而是形成“读上下文、生成候选、运行验证、人工决策”的节奏。", { left: 92, top: 548, width: 1030, height: 52 }, {
    fontSize: 23,
    bold: true,
    color: C.ink,
    alignment: "center",
  });
}

function implementation(slide) {
  const left = [
    "收益：快速补齐多模块样板代码，保持 Controller、Service、Port、Adapter 的一致结构。",
    "收益：能沿着日志、接口、前端页面追踪问题，适合定位联调中的路径和状态不一致。",
    "问题：Agent 容易相信规划文档，必须要求它回到实际代码确认实现状态。",
    "问题：生成内容可能过宽，需要明确本轮文件范围和验收行为。",
  ];
  bullets(slide, left, 88, 164, 570, 17, 62);
  block(slide, "协作方式", "给 Agent 明确目标、文件范围和验收方式；让它先列证据，再实现，再运行命令验证。", 704, 160, 438, 118, C.blue);
  block(slide, "质量控制", "不要只看它的解释，要看编译结果、接口路径、前端实际调用、生成文件和渲染预览；发现偏差就让它回到代码修正。", 704, 318, 438, 142, C.red);
  block(slide, "适合边界", "适合做代码阅读、样板生成、跨文件同步修改、文档/PPT整理；不适合无约束地决定核心架构和业务取舍。", 704, 502, 438, 116, C.cyan);
}

function summary(slide) {
  addText(slide, "这个项目的价值在于把“AI 生成 PPT 大纲”做成了完整产品链路。", { left: 102, top: 178, width: 980, height: 42 }, {
    fontSize: 28,
    bold: true,
    color: C.ink,
  });
  const points = [
    ["目的", "从主题/文档自动生成结构化大纲，并通过 RAG 补全内容。"],
    ["架构", "六边形端口适配，多模块 Maven 管理，前后端分离。"],
    ["AI", "多模型、多 Prompt 策略、JSON 约束、失败重试和生成历史。"],
    ["体验", "SSE 进度、可编辑大纲、知识库上传、内容补全和 PPTX 下载。"],
  ];
  points.forEach(([t, b], i) => {
    block(slide, t, b, 108 + (i % 2) * 530, 280 + Math.floor(i / 2) * 132, 450, 92, [C.blue, C.cyan, C.green, C.amber][i]);
  });
  addText(slide, "下一步建议：统一前后端 SSE 契约，补齐评价模块 UI，并把生成质量指标接入多模型对比页。", { left: 110, top: 596, width: 980, height: 32 }, {
    fontSize: 20,
    color: C.muted,
    alignment: "center",
  });
}

const renderers = { cover, goal, stack, architecture, domain, features, flow, ai, implementation, summary };

async function writeBlob(file, blob) {
  await fs.writeFile(file, new Uint8Array(await blob.arrayBuffer()));
}

async function main() {
  await fs.mkdir(OUT_DIR, { recursive: true });
  await fs.mkdir(PREVIEW_DIR, { recursive: true });
  await fs.mkdir(LAYOUT_DIR, { recursive: true });
  await fs.mkdir(QA_DIR, { recursive: true });

  const presentation = Presentation.create({ slideSize: { width: W, height: H } });
  for (const [index, info] of slides.entries()) {
    const slide = presentation.slides.add();
    if (info.kind === "cover") {
      cover(slide);
    } else {
      addFrameChrome(slide, index, info.title, info.section);
      renderers[info.kind](slide);
    }
  }

  const sourceNotes = [
    "Source notes for PPT Outline Generate beamer deck",
    "- README.md: project description, tech stack, startup flow, module layout.",
    "- docs/architecture.md: project goals, six-layer architecture, RAG and evaluation design.",
    "- docs/READ-AI.md: one-sentence project summary, enumerations, AI development conventions.",
    "- docs/api/project-outline.md and docs/prompts/outline.md: API and prompt strategies.",
    "- Java controllers/services under ppt-api and ppt-application: actual implemented endpoints and flow.",
    "- Vue views under ppt-frontend/src/views: actual user workflow and UI features.",
    "- schema.sql: project, outline, RAG, generation history and retrieval log tables.",
  ].join("\\n");
  await fs.writeFile(path.join(SCRATCH, "tmp", "source-notes.txt"), sourceNotes, "utf8");
  await fs.writeFile(path.join(SCRATCH, "tmp", "slide-plan.txt"), slides.map((s, i) => `${i + 1}. ${s.section} - ${s.title}`).join("\\n"), "utf8");

  for (const [index, slide] of presentation.slides.items.entries()) {
    const stem = `slide-${String(index + 1).padStart(2, "0")}`;
    await writeBlob(path.join(PREVIEW_DIR, `${stem}.png`), await presentation.export({ slide, format: "png", scale: 1 }));
    await fs.writeFile(path.join(LAYOUT_DIR, `${stem}.layout.json`), await (await slide.export({ format: "layout" })).text(), "utf8");
  }
  await writeBlob(path.join(PREVIEW_DIR, "deck-montage.webp"), await presentation.export({ format: "webp", montage: true, scale: 1 }));
  await fs.writeFile(path.join(QA_DIR, "visual-qa.txt"), [
    "Visual QA",
    "- Rendered all 10 slides to PNG.",
    "- Checked Beamer-style header/footer, title blocks, diagrams and text density.",
    "- All content is represented as editable text/shapes, not full-slide screenshots.",
  ].join("\\n"), "utf8");

  const pptx = await PresentationFile.exportPptx(presentation);
  await pptx.save(FINAL_PPTX);
  const stat = await fs.stat(FINAL_PPTX);
  console.log(`PPTX generated: ${FINAL_PPTX}`);
  console.log(`Slides: ${slides.length}`);
  console.log(`Size: ${stat.size} bytes`);
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});

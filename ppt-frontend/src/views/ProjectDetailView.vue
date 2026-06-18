<template>
  <div class="page-layout">
    <!-- Header -->
    <header class="page-header">
      <div class="header-inner">
        <el-button :icon="ArrowLeft" text @click="$router.push('/')">返回列表</el-button>
        <span class="page-title">{{ project?.title || '项目详情' }}</span>
        <el-tag :type="statusTagType(project?.status)" v-if="project">
          {{ statusLabel(project.status) }}
        </el-tag>
      </div>
    </header>

    <main class="detail-main">
      <div v-if="loadingProject" class="center-box">
        <el-skeleton :rows="5" animated />
      </div>

      <template v-else-if="project">
        <!-- 操作栏 -->
        <el-card class="action-bar" shadow="never">
          <div class="action-row">
            <!-- 模型 / 策略 选择 -->
            <el-select v-model="selectedProvider" style="width:130px" placeholder="AI 模型">
              <el-option label="DeepSeek" value="DEEPSEEK" />
              <el-option label="Qwen" value="QWEN" />
              <el-option label="GLM" value="GLM" />
            </el-select>
            <el-select v-model="selectedStrategy" style="width:160px" placeholder="Prompt 策略">
              <el-option label="COT（思维链）" value="COT" />
              <el-option label="Few-Shot（示例）" value="FEW_SHOT" />
              <el-option label="COT+Few-Shot" value="COT_FEW_SHOT" />
            </el-select>

            <!-- 生成大纲 -->
            <el-button
              type="primary"
              :icon="MagicStick"
              :loading="generating"
              :disabled="generating || isGenerating"
              @click="handleGenerate"
            >
              {{ generating || isGenerating ? '生成中...' : '重新生成大纲' }}
            </el-button>

            <!-- 多模型对比 -->
            <el-button
              type="warning"
              :icon="Operation"
              :disabled="generating || isGenerating"
              @click="$router.push(`/projects/${projectId}/compare`)"
            >
              多模型对比
            </el-button>

            <!-- 下载 PPTX -->
            <div class="download-group">
              <el-select v-model="selectedTheme" style="width:150px" size="default">
                <el-option label="蓝色商务" value="BLUE_BUSINESS" />
                <el-option label="白色简约" value="WHITE_MINIMAL" />
                <el-option label="深色科技" value="DARK_TECH" />
              </el-select>
              <el-button
                :loading="previewLoading"
                :disabled="!hasOutline || previewLoading"
                @click="handlePreview"
              >
                Preview PPT
              </el-button>
              <el-button
                :icon="Download"
                :loading="downloading"
                :disabled="!hasOutline || downloading"
                @click="handleDownload"
              >
                下载 PPTX
              </el-button>
            </div>

            <!-- 补全内容 -->
            <el-button
              type="success"
              :icon="DocumentChecked"
              :loading="enriching"
              :disabled="!hasOutline || enriching || isEnriching"
              @click="handleEnrich"
            >
              {{ enriching || isEnriching ? '补全中...' : '补全内容' }}
            </el-button>
          </div>

          <!-- SSE 进度条 -->
          <div v-if="generating || isGenerating" class="progress-section">
            <el-steps :active="stepIndex" align-center finish-status="success" process-status="process">
              <el-step title="排队" description="等待处理" />
              <el-step title="生成中" description="LLM 生成大纲" />
              <el-step title="校验中" description="JSON Schema 校验" />
              <el-step title="持久化" description="保存到数据库" />
              <el-step title="完成" description="大纲已就绪" />
            </el-steps>
            <div v-if="sseMessage" class="sse-message">
              <el-icon class="is-loading"><Loading /></el-icon>
              {{ sseMessage }}
            </div>
          </div>

          <!-- 内容补全进度 -->
          <div v-if="enriching || isEnriching" class="progress-section">
            <el-progress
              :percentage="enrichProgress"
              :status="enrichProgress >= 100 ? 'success' : ''"
              striped
              striped-flow
              :duration="10"
            />
            <div v-if="enrichMessage" class="sse-message">
              <el-icon class="is-loading"><Loading /></el-icon>
              {{ enrichMessage }}
            </div>
          </div>

          <!-- 错误提示 -->
          <el-alert v-if="sseError" type="error" :title="sseError" show-icon :closable="false" style="margin-top:12px" />
        </el-card>

        <!-- 大纲树 -->
        <el-card v-if="hasOutline" class="outline-card" shadow="never">
          <template #header>
            <div class="card-header-row">
              <span class="section-title">
                <el-icon><List /></el-icon> 大纲结构
              </span>
              <span class="outline-meta">
                {{ outline.chapters?.length || 0 }} 章 ·
                {{ totalPages }} 页
              </span>
            </div>
          </template>

          <div class="outline-actions">
            <template v-if="outlineEditing">
              <el-button size="small" @click="cancelOutlineEdit">取消</el-button>
              <el-button size="small" type="primary" :loading="savingOutline" @click="saveOutlineEdit">保存大纲</el-button>
            </template>
            <el-button
              v-else
              size="small"
              type="primary"
              plain
              :disabled="isGenerating || isEnriching"
              @click="startOutlineEdit"
            >
              编辑大纲
            </el-button>
          </div>

          <el-collapse v-if="!outlineEditing" v-model="expandedChapters">
            <el-collapse-item
              v-for="chapter in outline.chapters"
              :key="chapter.chapterId"
              :name="chapter.chapterId"
            >
              <template #title>
                <div class="chapter-title">
                  <el-tag type="primary" size="small" style="margin-right:8px">
                    第 {{ chapter.order }} 章
                  </el-tag>
                  <span>{{ chapter.title }}</span>
                  <span class="chapter-page-count">{{ chapter.pages?.length || 0 }} 页</span>
                </div>
              </template>

              <div class="pages-list">
                <div
                  v-for="page in chapter.pages"
                  :key="page.pageId"
                  class="page-item"
                >
                  <div class="page-headline">
                    <el-icon size="14" color="#1565C0"><Document /></el-icon>
                    <span>{{ page.headline }}</span>
                    <el-tag
                      v-if="page.contentStatus === 'ENRICHED'"
                      size="small"
                      type="success"
                      style="margin-left:8px"
                    >已补全</el-tag>
                    <el-tag
                      v-else-if="page.contentStatus === 'RETRIEVING'"
                      size="small"
                      type="warning"
                      style="margin-left:8px"
                    >检索中</el-tag>
                    <el-tag
                      v-else-if="page.contentStatus === 'FAILED'"
                      size="small"
                      type="danger"
                      style="margin-left:8px"
                    >失败</el-tag>
                  </div>
                  <div class="keypoints-row">
                    <el-tag
                      v-for="(kp, idx) in page.keyPoints"
                      :key="idx"
                      size="small"
                      type="info"
                      class="kp-tag"
                    >
                      {{ kp }}
                    </el-tag>
                  </div>
                  <!-- Enriched text (only show when ENRICHED) -->
                  <div v-if="page.contentStatus === 'ENRICHED' && page.enrichedText" class="enriched-text">
                    <el-divider content-position="left"><span style="font-size:12px;color:#909399">RAG 扩写内容</span></el-divider>
                    <p class="enriched-paragraph">{{ page.enrichedText }}</p>
                    <div v-if="page.citations?.length" class="citations-row">
                      <span style="font-size:12px;color:#909399">引用：</span>
                      <el-tag
                        v-for="cit in page.citations"
                        :key="cit.index"
                        size="small"
                        type="info"
                        style="margin-right:4px"
                      >[{{ cit.index }}] {{ cit.source }}</el-tag>
                    </div>
                  </div>
                </div>
              </div>
            </el-collapse-item>
          </el-collapse>

          <div v-else class="outline-editor">
            <div
              v-for="(chapter, chapterIndex) in editableOutline.chapters"
              :key="chapter.chapterId"
              class="edit-chapter"
            >
              <div class="edit-chapter-head">
                <el-tag type="primary" size="small">Chapter {{ chapterIndex + 1 }}</el-tag>
                <el-input
                  v-model="chapter.title"
                  maxlength="80"
                  show-word-limit
                  placeholder="章节标题"
                />
              </div>
              <el-input
                v-model="chapter.speakerNotes"
                type="textarea"
                :rows="2"
                maxlength="300"
                show-word-limit
                placeholder="章节演讲备注"
              />

              <div class="edit-pages">
                <div
                  v-for="(page, pageIndex) in chapter.pages"
                  :key="page.pageId"
                  class="edit-page"
                >
                  <div class="edit-page-head">
                    <el-tag size="small" type="info">Slide {{ pageIndex + 1 }}</el-tag>
                    <el-input
                      v-model="page.headline"
                      maxlength="100"
                      show-word-limit
                      placeholder="页面标题"
                    />
                  </div>
                  <div class="edit-keypoints">
                    <div
                      v-for="(kp, kpIndex) in page.keyPoints"
                      :key="kpIndex"
                      class="edit-keypoint"
                    >
                      <el-input
                        v-model="page.keyPoints[kpIndex]"
                        maxlength="120"
                        show-word-limit
                        :placeholder="`要点 ${kpIndex + 1}`"
                      />
                      <el-button text type="danger" @click="removeKeyPoint(page, kpIndex)">删除</el-button>
                    </div>
                    <el-button
                      size="small"
                      plain
                      :disabled="page.keyPoints.length >= 8"
                      @click="addKeyPoint(page)"
                    >
                      添加要点
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-card>

        <!-- 空状态：大纲未生成 -->
        <el-card v-else-if="!generating && !isGenerating" class="outline-card" shadow="never">
          <el-empty description="大纲尚未生成，点击「重新生成大纲」开始">
            <el-button type="primary" @click="handleGenerate">立即生成</el-button>
          </el-empty>
        </el-card>

        <!-- 项目信息 -->
        <el-card class="info-card" shadow="never">
          <template #header><span class="section-title"><el-icon><InfoFilled /></el-icon> 项目信息</span></template>
          <el-descriptions :column="3" border size="small">
            <el-descriptions-item label="输入类型">{{ project.sourceType }}</el-descriptions-item>
            <el-descriptions-item label="目标页数">{{ project.targetPageCount }}</el-descriptions-item>
            <el-descriptions-item label="语言">{{ project.language }}</el-descriptions-item>
            <el-descriptions-item label="AI 模型">{{ project.modelConfig?.provider }}</el-descriptions-item>
            <el-descriptions-item label="Prompt 策略">{{ project.promptStrategy }}</el-descriptions-item>
            <el-descriptions-item label="目标受众">{{ project.targetAudience || '—' }}</el-descriptions-item>
            <el-descriptions-item label="主题/文档" :span="3">
              <el-text truncated style="max-width:600px">{{ project.sourceText }}</el-text>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 参考文档上传 -->
        <el-card class="info-card" shadow="never">
          <template #header>
            <div class="card-header-row">
              <span class="section-title"><el-icon><Upload /></el-icon> 参考文档</span>
              <el-button size="small" text @click="loadDocuments">刷新</el-button>
            </div>
          </template>

          <el-upload
            action="/api/v1/knowledge/documents"
            :data="{ scope: 'PROJECT', projectId: projectId }"
            :accept="'.pdf,.txt,.md,.markdown'"
            :before-upload="beforeUpload"
            :on-success="onUploadSuccess"
            :on-error="onUploadError"
            :show-file-list="false"
            :limit="10"
            drag
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽或 <em>点击上传</em> PDF / TXT / Markdown</div>
            <template #tip>
              <div class="el-upload__tip">文件大小 ≤ 50MB，上传后自动触发 RAG 索引</div>
            </template>
          </el-upload>

          <!-- 已上传文档列表 -->
          <el-table
            v-if="documents.length > 0"
            :data="documents"
            style="margin-top:16px"
            size="small"
          >
            <el-table-column prop="fileName" label="文件名" min-width="200" />
            <el-table-column prop="charCount" label="字符数" width="100" />
            <el-table-column prop="chunkCount" label="分块数" width="80" />
            <el-table-column prop="status" label="索引状态" width="130">
              <template #default="{ row }">
                <el-tooltip
                  v-if="row.status === 'FAILED' && row.errorMessage"
                  :content="row.errorMessage"
                  placement="top"
                  :max-width="300"
                >
                  <el-tag :type="docStatusType(row.status)" size="small">{{ docStatusLabel(row.status) }}</el-tag>
                </el-tooltip>
                <el-tag v-else :type="docStatusType(row.status)" size="small">{{ docStatusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 'FAILED' || row.status === 'PENDING'"
                  type="primary" size="small" text
                  @click="handleRetryIndex(row.docId)"
                >重试</el-button>
                <el-button type="danger" size="small" text @click="handleDeleteDoc(row.docId)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-else-if="!loadingDocs" description="暂无参考文档" :image-size="60" />
        </el-card>
      </template>
    </main>

    <el-dialog
      v-model="previewVisible"
      title="PPT Preview"
      width="86vw"
      top="4vh"
      class="ppt-preview-dialog"
      destroy-on-close
    >
      <div v-if="previewLoading" class="preview-loading">
        <el-skeleton :rows="6" animated />
      </div>
      <el-empty v-else-if="!previewSlides.length" description="No preview available" />
      <div v-else class="preview-slides">
        <div
          v-for="slide in previewSlides"
          :key="slide.pageNumber"
          class="preview-slide"
        >
          <div class="preview-slide-title">Slide {{ slide.pageNumber }}</div>
          <img :src="slide.imageUrl" :alt="`Slide ${slide.pageNumber}`" />
        </div>
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">Close</el-button>
        <el-button type="primary" :loading="downloading" @click="handleDownload">
          Download PPTX
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, MagicStick, Download, Loading, List, Document, InfoFilled, Operation, Upload, UploadFilled, DocumentChecked } from '@element-plus/icons-vue'
import { getProject, getOutline, updateOutline, triggerGenerate, downloadPptx, previewPptx, listKnowledgeDocs, deleteKnowledgeDoc, retryIndexDoc, triggerEnrich } from '../api'

const route = useRoute()
const projectId = route.params.id

const loadingProject = ref(false)
const project = ref(null)
const outline = ref(null)
const generating = ref(false)
const downloading = ref(false)
const previewLoading = ref(false)
const previewVisible = ref(false)
const previewSlides = ref([])
const sseMessage = ref('')
const sseError = ref('')
const stepIndex = ref(0)
const selectedTheme = ref('BLUE_BUSINESS')
const selectedProvider = ref('DEEPSEEK')
const selectedStrategy = ref('COT')
const expandedChapters = ref([])
const outlineEditing = ref(false)
const savingOutline = ref(false)
const editableOutline = ref({ chapters: [] })

// ---- Content enrichment ----
const enriching = ref(false)
const enrichMessage = ref('')
const enrichProgress = ref(0)

// ---- Document upload ----
const documents = ref([])
const loadingDocs = ref(false)

let eventSource = null

const isGenerating = computed(() =>
  project.value?.status === 'OUTLINE_GENERATING'
)

const isEnriching = computed(() =>
  project.value?.status === 'CONTENT_ENRICHING'
)

const hasOutline = computed(() =>
  outline.value?.chapters?.length > 0
)

const totalPages = computed(() =>
  outline.value?.chapters?.reduce((sum, ch) => sum + (ch.pages?.length || 0), 0) || 0
)

const STAGE_STEP = { QUEUED: 0, GENERATING: 1, VALIDATING: 2, PERSISTING: 3, DONE: 4 }

// ---- Load project ----

async function loadProject() {
  loadingProject.value = true
  try {
    const res = await getProject(projectId)
    project.value = res.data
    // 初始化选择器的默认值
    if (project.value?.modelConfig?.provider) {
      selectedProvider.value = project.value.modelConfig.provider
    }
    if (project.value?.promptStrategy) {
      selectedStrategy.value = project.value.promptStrategy
    }
    await loadOutline()
    // 若状态为 GENERATING，自动接入 SSE
    if (project.value?.status === 'OUTLINE_GENERATING') {
      subscribeSSE()
    }
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loadingProject.value = false
  }
}

async function loadOutline() {
  try {
    const res = await getOutline(projectId)
    outline.value = res.data
    outlineEditing.value = false
    if (outline.value?.chapters?.length > 0) {
      expandedChapters.value = [outline.value.chapters[0]?.chapterId]
    }
  } catch {
    // 大纲尚未生成时忽略错误
  }
}

function cloneOutline(source) {
  return JSON.parse(JSON.stringify(source || { chapters: [] }))
}

function startOutlineEdit() {
  editableOutline.value = cloneOutline(outline.value)
  editableOutline.value.chapters = editableOutline.value.chapters || []
  editableOutline.value.chapters.forEach(chapter => {
    chapter.pages = chapter.pages || []
    chapter.pages.forEach(page => {
      page.keyPoints = Array.isArray(page.keyPoints) ? page.keyPoints : []
    })
  })
  outlineEditing.value = true
}

function cancelOutlineEdit() {
  outlineEditing.value = false
  editableOutline.value = { chapters: [] }
}

function addKeyPoint(page) {
  if (!Array.isArray(page.keyPoints)) page.keyPoints = []
  if (page.keyPoints.length < 8) {
    page.keyPoints.push('')
  }
}

function removeKeyPoint(page, index) {
  page.keyPoints.splice(index, 1)
}

function normalizeEditableOutline() {
  const draft = cloneOutline(editableOutline.value)
  draft.projectId = projectId
  draft.chapters = (draft.chapters || []).map((chapter, chapterIndex) => ({
    ...chapter,
    order: chapterIndex + 1,
    title: (chapter.title || '').trim(),
    speakerNotes: (chapter.speakerNotes || '').trim(),
    pages: (chapter.pages || []).map((page, pageIndex) => ({
      ...page,
      order: pageIndex + 1,
      headline: (page.headline || '').trim(),
      keyPoints: (page.keyPoints || []).map(kp => (kp || '').trim()).filter(Boolean),
      contentStatus: page.contentStatus || 'PENDING'
    }))
  }))
  return draft
}

function validateOutlineDraft(draft) {
  for (const chapter of draft.chapters || []) {
    if (!chapter.title) return '章节标题不能为空'
    for (const page of chapter.pages || []) {
      if (!page.headline) return '页面标题不能为空'
      if (!page.keyPoints?.length) return '每页至少保留一个要点'
    }
  }
  return ''
}

async function saveOutlineEdit() {
  const draft = normalizeEditableOutline()
  const error = validateOutlineDraft(draft)
  if (error) {
    ElMessage.warning(error)
    return
  }

  savingOutline.value = true
  try {
    await updateOutline(projectId, draft)
    outline.value = draft
    outlineEditing.value = false
    editableOutline.value = { chapters: [] }
    await loadOutline()
    ElMessage.success('大纲已保存')
  } catch (e) {
    ElMessage.error('保存失败：' + e.message)
  } finally {
    savingOutline.value = false
  }
}

// ---- Generate ----

async function handleGenerate() {
  generating.value = true
  sseError.value = ''
  sseMessage.value = ''
  stepIndex.value = 0
  try {
    await triggerGenerate(projectId, {
      promptStrategy: selectedStrategy.value,
      modelProvider: selectedProvider.value
    })
    subscribeSSE()
  } catch (e) {
    generating.value = false
    ElMessage.error(e.message)
  }
}

function subscribeSSE() {
  if (eventSource) { eventSource.close() }

  const url = `/api/v1/projects/${projectId}/outlines/stream`
  eventSource = new EventSource(url)

  eventSource.addEventListener('PROGRESS', e => {
    const data = JSON.parse(e.data)
    sseMessage.value = data.message || ''
    stepIndex.value = STAGE_STEP[data.stage] ?? stepIndex.value
  })

  eventSource.addEventListener('DONE', async () => {
    stepIndex.value = 4
    sseMessage.value = ''
    generating.value = false
    eventSource.close()
    // 重新加载数据
    await loadProject()
    ElMessage.success('大纲生成完成！')
  })

  eventSource.addEventListener('ERROR', e => {
    const data = JSON.parse(e.data)
    sseError.value = data.message || 'LLM 生成失败'
    generating.value = false
    eventSource.close()
  })

  eventSource.onerror = () => {
    if (generating.value) {
      sseError.value = 'SSE 连接中断'
      generating.value = false
    }
    eventSource.close()
  }
}

// ---- Enrich ----

async function handleEnrich() {
  enriching.value = true
  enrichMessage.value = ''
  enrichProgress.value = 0
  try {
    const res = await triggerEnrich(projectId, null)
    const jobId = res.data?.jobId
    if (jobId) subscribeEnrichSSE(jobId)
  } catch (e) {
    enriching.value = false
    ElMessage.error(e.message)
  }
}

function subscribeEnrichSSE(jobId) {
  const url = `/api/v1/content/enrich/stream?jobId=${jobId}`
  const enrichSource = new EventSource(url)

  enrichSource.addEventListener('PROGRESS', e => {
    const data = JSON.parse(e.data)
    enrichMessage.value = data.message || ''
    enrichProgress.value = data.progress || 0
  })

  enrichSource.addEventListener('DONE', async () => {
    enrichProgress.value = 100
    enrichMessage.value = '内容补全完成！'
    enriching.value = false
    enrichSource.close()
    await loadProject()
    ElMessage.success('内容补全完成！')
  })

  enrichSource.addEventListener('ERROR', e => {
    const data = JSON.parse(e.data)
    ElMessage.error(data.message || '内容补全失败')
    enriching.value = false
    enrichSource.close()
  })

  enrichSource.onerror = () => {
    if (enriching.value) {
      ElMessage.error('SSE 连接中断')
      enriching.value = false
    }
    enrichSource.close()
  }
}

// ---- Documents ----

async function loadDocuments() {
  loadingDocs.value = true
  try {
    const res = await listKnowledgeDocs(projectId)
    documents.value = res.data?.items || []
  } catch {
    // 忽略错误
  } finally {
    loadingDocs.value = false
  }
}

function beforeUpload(file) {
  const allowed = ['.pdf', '.txt', '.md', '.markdown']
  const ext = '.' + file.name.split('.').pop().toLowerCase()
  if (!allowed.includes(ext)) {
    ElMessage.error('仅支持 PDF / TXT / Markdown 格式')
    return false
  }
  if (file.size > 50 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 50MB')
    return false
  }
  return true
}

function onUploadSuccess(response) {
  if (response.code === 0) {
    ElMessage.success('上传成功，正在建立索引...')
    loadDocuments()
  } else {
    ElMessage.error(response.message || '上传失败')
  }
}

function onUploadError() {
  ElMessage.error('上传失败，请重试')
}

async function handleDeleteDoc(docId) {
  try {
    await deleteKnowledgeDoc(docId)
    ElMessage.success('文档已删除')
    loadDocuments()
  } catch (e) {
    ElMessage.error('删除失败：' + e.message)
  }
}

async function handleRetryIndex(docId) {
  try {
    await retryIndexDoc(docId)
    ElMessage.success('已重新触发索引，请稍候刷新查看结果')
    // 延迟刷新让后端异步任务有时间启动
    setTimeout(() => loadDocuments(), 2000)
  } catch (e) {
    ElMessage.error('重试失败：' + e.message)
  }
}

function docStatusLabel(s) {
  const map = { PENDING: '待处理', PROCESSING: '索引中', DONE: '已完成', FAILED: '失败' }
  return map[s] || s
}

function docStatusType(s) {
  if (s === 'DONE') return 'success'
  if (s === 'FAILED') return 'danger'
  if (s === 'PROCESSING') return 'warning'
  return 'info'
}

// ---- Download ----

async function handlePreview() {
  previewVisible.value = true
  previewLoading.value = true
  previewSlides.value = []
  try {
    const res = await previewPptx(projectId, selectedTheme.value)
    previewSlides.value = res.data?.slides || []
  } catch (e) {
    ElMessage.error('Preview failed: ' + e.message)
    previewVisible.value = false
  } finally {
    previewLoading.value = false
  }
}

async function handleDownload() {
  downloading.value = true
  try {
    await downloadPptx(projectId, selectedTheme.value)
  } catch (e) {
    ElMessage.error('下载失败：' + e.message)
  } finally {
    downloading.value = false
  }
}

// ---- Helpers ----

function statusLabel(s) {
  const map = {
    CREATED: '已创建', OUTLINE_GENERATING: '生成中',
    OUTLINE_DONE: '大纲完成', CONTENT_ENRICHING: '补全中',
    CONTENT_DONE: '内容完成', EVALUATING: '评估中',
    EVALUATED: '已评估', FAILED: '失败'
  }
  return map[s] || s
}

function statusTagType(s) {
  if (s === 'FAILED') return 'danger'
  if (s === 'OUTLINE_DONE' || s === 'CONTENT_DONE' || s === 'EVALUATED') return 'success'
  if (s === 'OUTLINE_GENERATING' || s === 'CONTENT_ENRICHING' || s === 'EVALUATING') return 'warning'
  return 'info'
}

onMounted(() => {
  loadProject()
  loadDocuments()
})
onUnmounted(() => { if (eventSource) eventSource.close() })
</script>

<style scoped>
.page-layout { min-height: 100vh; background: #f5f7fa; }

.page-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  position: sticky; top: 0; z-index: 100;
}
.header-inner {
  max-width: 1100px; margin: 0 auto;
  padding: 14px 24px;
  display: flex; align-items: center; justify-content: space-between;
}
.page-title { font-size: 16px; font-weight: 600; }

.detail-main { max-width: 1100px; margin: 0 auto; padding: 28px 24px; display: flex; flex-direction: column; gap: 20px; }

.center-box { display: flex; justify-content: center; padding: 60px 0; }

/* Action bar */
.action-bar {}
.action-row { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.download-group { display: flex; align-items: center; gap: 8px; margin-left: auto; }

.preview-loading { padding: 24px; }
.preview-slides { max-height: 72vh; overflow-y: auto; padding: 4px 10px 12px; background: #f5f7fa; }
.preview-slide { max-width: 960px; margin: 0 auto 18px; }
.preview-slide-title { margin: 4px 0 8px; font-size: 13px; color: #606266; font-weight: 600; }
.preview-slide img { display: block; width: 100%; border: 1px solid #dcdfe6; border-radius: 6px; background: #fff; box-shadow: 0 8px 24px rgba(31, 45, 61, 0.08); }
:deep(.ppt-preview-dialog .el-dialog__body) { padding: 10px 18px; background: #f5f7fa; }

.progress-section { margin-top: 24px; }
.sse-message { margin-top: 12px; color: #606266; font-size: 14px; display: flex; align-items: center; gap: 6px; }

/* Outline */
.section-title { display: flex; align-items: center; gap: 6px; font-weight: 600; font-size: 15px; }
.card-header-row { display: flex; align-items: center; justify-content: space-between; }
.outline-meta { font-size: 13px; color: #909399; }

.chapter-title { display: flex; align-items: center; gap: 4px; font-weight: 500; width: 100%; }
.chapter-page-count { margin-left: auto; font-size: 12px; color: #909399; padding-right: 12px; }
.outline-actions { display: flex; justify-content: flex-end; gap: 8px; margin: 0 0 12px; }

.pages-list { display: flex; flex-direction: column; gap: 12px; padding: 4px 0; }
.page-item { background: #fafafa; border-radius: 8px; padding: 12px 16px; border: 1px solid #f0f0f0; }
.page-headline { display: flex; align-items: center; gap: 6px; font-weight: 500; margin-bottom: 8px; }

.outline-editor { display: flex; flex-direction: column; gap: 16px; }
.edit-chapter { border: 1px solid #e4e7ed; border-radius: 8px; padding: 14px; background: #fff; }
.edit-chapter-head,
.edit-page-head,
.edit-keypoint { display: flex; align-items: center; gap: 10px; }
.edit-chapter-head { margin-bottom: 10px; }
.edit-pages { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
.edit-page { padding: 12px; border: 1px solid #ebeef5; border-radius: 8px; background: #fafafa; }
.edit-page-head { margin-bottom: 10px; }
.edit-keypoints { display: flex; flex-direction: column; gap: 8px; }
.edit-keypoint .el-button { flex: 0 0 auto; }

.keypoints-row { display: flex; flex-wrap: wrap; gap: 6px; }
.kp-tag { max-width: 300px; overflow: hidden; text-overflow: ellipsis; }

.enriched-text { margin-top: 10px; }
.enriched-paragraph { font-size: 13px; color: #444; line-height: 1.8; margin: 6px 0 0; }
.citations-row { display: flex; flex-wrap: wrap; align-items: center; gap: 4px; margin-top: 6px; }

/* Info card */
.info-card {}
</style>

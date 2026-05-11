<template>
  <div class="compare-layout">
    <!-- Header -->
    <header class="compare-header">
      <div class="header-inner">
        <el-button :icon="ArrowLeft" text @click="$router.push(`/projects/${projectId}`)">返回详情</el-button>
        <span class="page-title">多模型 / 多策略大纲对比</span>
        <el-tag type="info" v-if="projectId">项目 {{ projectId.slice(0, 8) }}…</el-tag>
      </div>
    </header>

    <main class="compare-main">
      <!-- 变体配置区 -->
      <el-card shadow="never" class="config-card">
        <template #header>
          <div class="card-header-row">
            <span class="section-title"><el-icon><Setting /></el-icon> 对比变体配置</span>
            <el-button type="primary" :icon="Plus" @click="addVariant" :disabled="variants.length >= 6">添加变体</el-button>
          </div>
        </template>

        <el-table :data="variants" style="width:100%">
          <el-table-column label="序号" width="60">
            <template #default="{ $index }">{{ $index + 1 }}</template>
          </el-table-column>
          <el-table-column label="AI 模型" min-width="130">
            <template #default="{ row }">
              <el-select v-model="row.modelProvider" style="width:100%">
                <el-option label="DeepSeek" value="DEEPSEEK" />
                <el-option label="Qwen" value="QWEN" />
                <el-option label="GLM" value="GLM" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="模型版本" min-width="140">
            <template #default="{ row }">
              <el-select v-model="row.modelId" style="width:100%">
                <template v-if="row.modelProvider === 'DEEPSEEK'">
                  <el-option label="deepseek-chat" value="deepseek-chat" />
                  <el-option label="deepseek-reasoner" value="deepseek-reasoner" />
                </template>
                <template v-else-if="row.modelProvider === 'QWEN'">
                  <el-option label="qwen-plus" value="qwen-plus" />
                  <el-option label="qwen-max" value="qwen-max" />
                  <el-option label="qwen-turbo" value="qwen-turbo" />
                </template>
                <template v-else>
                  <el-option label="glm-4" value="glm-4" />
                  <el-option label="glm-4-flash" value="glm-4-flash" />
                </template>
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="Prompt 策略" min-width="160">
            <template #default="{ row }">
              <el-select v-model="row.promptStrategy" style="width:100%">
                <el-option label="COT（思维链）" value="COT" />
                <el-option label="Few-Shot（示例）" value="FEW_SHOT" />
                <el-option label="COT + Few-Shot" value="COT_FEW_SHOT" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{ $index }">
              <el-button type="danger" text :icon="Delete" @click="removeVariant($index)" :disabled="variants.length <= 2" />
            </template>
          </el-table-column>
        </el-table>

        <div style="margin-top:16px; display:flex; gap:12px">
          <el-button
            type="primary"
            :icon="VideoPlay"
            :loading="comparing"
            @click="handleCompare"
          >
            开始对比生成
          </el-button>
          <el-text type="info" v-if="variants.length > 0">{{ variants.length }} 个变体将并行生成</el-text>
        </div>

        <!-- 状态提示 -->
        <el-alert v-if="compareError" type="error" :title="compareError" show-icon :closable="false" style="margin-top:12px" />
        <el-alert v-if="compareSuccess" type="success" title="所有变体生成完成！请查看下方对比结果。" show-icon :closable="false" style="margin-top:12px" />
        <div v-if="comparing" style="margin-top:12px; display:flex; align-items:center; gap:8px;">
          <el-icon class="is-loading"><Loading /></el-icon>
          <el-text>正在并行生成变体，请稍候…（每 5 秒轮询一次，最长等待 3 分钟）</el-text>
        </div>
      </el-card>

      <!-- 对比结果区 -->
      <el-card v-if="results.length > 0" shadow="never" class="result-card">
        <template #header>
          <div class="card-header-row">
            <span class="section-title"><el-icon><DataAnalysis /></el-icon> 对比结果（{{ results.length }} 个变体）</span>
            <el-text type="info" v-if="comparisonId">对比ID: {{ comparisonId.slice(0, 8) }}…</el-text>
          </div>
        </template>

        <div class="results-grid" :style="{ gridTemplateColumns: `repeat(${results.length}, 1fr)` }">
          <div
            v-for="(result, idx) in results"
            :key="idx"
            class="result-column"
            :class="{ 'is-winner': result.isWinner }"
          >
            <!-- 变体标题 -->
            <div class="variant-header">
              <el-tag :type="providerTagType(result.variant.modelProvider)" size="large">
                {{ result.variant.modelProvider }}
              </el-tag>
              <div class="variant-meta">
                <el-tag size="small" type="info">{{ result.variant.modelId }}</el-tag>
                <el-tag size="small" :type="strategyTagType(result.variant.promptStrategy)">
                  {{ strategyLabel(result.variant.promptStrategy) }}
                </el-tag>
              </div>
              <div v-if="result.durationMs > 0" class="duration-badge">
                ⏱ {{ (result.durationMs / 1000).toFixed(1) }}s
              </div>
              <el-button
                v-if="!result.error"
                type="primary"
                size="small"
                text
                :loading="applyingWinner"
                :disabled="applyingWinner || result.isWinner"
                @click="setWinner(idx)"
              >
                {{ result.isWinner ? '✓ 已选为主版本' : '设为主版本' }}
              </el-button>
            </div>

            <!-- 错误状态 -->
            <el-alert v-if="result.error" type="error" :title="result.error" show-icon :closable="false" style="margin:8px 0" />

            <!-- 大纲内容 -->
            <template v-else-if="result.outline">
              <div
                v-for="chapter in result.outline.chapters"
                :key="chapter.order"
                class="chapter-block"
                :class="{ 'diff-chapter': isDiffChapter(chapter, idx) }"
              >
                <div class="chapter-header">
                  <el-tag size="small" type="primary">Ch.{{ chapter.order }}</el-tag>
                  <span class="chapter-title">{{ chapter.title }}</span>
                </div>
                <div
                  v-for="page in chapter.pages"
                  :key="page.order"
                  class="page-block"
                >
                  <div class="page-headline">{{ page.headline }}</div>
                  <ul class="keypoints-list">
                    <li v-for="(kp, ki) in page.keyPoints" :key="ki">{{ kp }}</li>
                  </ul>
                </div>
              </div>
            </template>
          </div>
        </div>
      </el-card>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, Plus, Delete, VideoPlay, Setting, Loading, DataAnalysis } from '@element-plus/icons-vue'
import { getProject, compareOutlines, getComparison, applyComparison } from '../api'

const route = useRoute()
const router = useRouter()
const projectId = route.params.id

const project = ref(null)
const comparing = ref(false)
const compareError = ref('')
const compareSuccess = ref(false)
const comparisonId = ref('')
const results = ref([])

// 默认变体配置
const variants = ref([
  { modelProvider: 'DEEPSEEK', modelId: 'deepseek-chat', promptStrategy: 'COT' },
  { modelProvider: 'QWEN',     modelId: 'qwen-plus',     promptStrategy: 'COT' },
  { modelProvider: 'GLM',      modelId: 'glm-4',         promptStrategy: 'COT' }
])

function addVariant() {
  variants.value.push({ modelProvider: 'DEEPSEEK', modelId: 'deepseek-chat', promptStrategy: 'COT' })
}

function removeVariant(idx) {
  variants.value.splice(idx, 1)
}

async function handleCompare() {
  if (variants.value.length === 0) return
  comparing.value = true
  compareError.value = ''
  compareSuccess.value = false
  results.value = []

  try {
    const res = await compareOutlines(projectId, variants.value)
    comparisonId.value = res.data.comparisonId

    // Poll for results via GET /api/v1/outlines/comparisons/{id}
    await pollCompareResults(res.data.comparisonId)
  } catch (e) {
    compareError.value = e.message
  } finally {
    comparing.value = false
  }
}

async function pollCompareResults(cmpId) {
  // Poll GET /api/v1/outlines/comparisons/{cmpId} every 5s, max 3 minutes
  const maxAttempts = 36
  for (let attempt = 0; attempt < maxAttempts; attempt++) {
    await new Promise(resolve => setTimeout(resolve, 5000))
    try {
      const res = await getComparison(cmpId)
      const payload = res.data
      // 202 PENDING means still running
      if (payload?.status === 'PENDING') continue
      // Got results
      if (payload?.variants) {
        buildResults(payload.variants)
        compareSuccess.value = true
        return
      }
    } catch {
      // network error, keep polling
    }
  }
  // Timeout
  compareError.value = '生成超时，请稍后重试或刷新页面查看。'
}

function buildResults(variantData) {
  results.value = variantData.map(v => ({
    variant: { modelProvider: v.modelProvider, modelId: v.modelId, promptStrategy: v.strategy },
    outline: v.outlineJson ? JSON.parse(v.outlineJson) : null,
    durationMs: v.durationMs || 0,
    error: v.error || null,
    isWinner: false
  }))
}

const applyingWinner = ref(false)

async function setWinner(idx) {
  const variant = results.value[idx].variant
  applyingWinner.value = true
  try {
    await applyComparison(comparisonId.value, variant.modelId)
    results.value.forEach((r, i) => { r.isWinner = (i === idx) })
    ElMessage.success('已设为项目主版本，正在跳转...')
    setTimeout(() => router.push(`/projects/${projectId}`), 1200)
  } catch (e) {
    ElMessage.error('设置失败：' + e.message)
  } finally {
    applyingWinner.value = false
  }
}

function isDiffChapter(chapter, variantIdx) {
  if (results.value.length < 2 || variantIdx === 0) return false
  const firstChapters = results.value[0].outline?.chapters || []
  const same = firstChapters.find(c => c.order === chapter.order)
  if (!same) return true
  return same.title !== chapter.title
}

function providerTagType(p) {
  return { DEEPSEEK: 'primary', QWEN: 'success', GLM: 'warning' }[p] || 'info'
}

function strategyTagType(s) {
  return { COT: 'primary', FEW_SHOT: 'success', COT_FEW_SHOT: 'warning' }[s] || 'info'
}

function strategyLabel(s) {
  return { COT: 'COT', FEW_SHOT: 'Few-Shot', COT_FEW_SHOT: 'COT+FS' }[s] || s
}

onMounted(async () => {
  try {
    const res = await getProject(projectId)
    project.value = res.data
  } catch {}

  // 若 URL 携带 comparisonId（从新建项目跳转而来），自动开始轮询
  const queryComparisonId = route.query.comparisonId
  if (queryComparisonId) {
    comparisonId.value = queryComparisonId
    comparing.value = true
    compareError.value = ''
    try {
      await pollCompareResults(queryComparisonId)
    } catch (e) {
      compareError.value = e.message
    } finally {
      comparing.value = false
    }
  }
})
</script>

<style scoped>
.compare-layout { min-height: 100vh; background: #f5f7fa; }

.compare-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  position: sticky; top: 0; z-index: 100;
}
.header-inner {
  max-width: 1400px; margin: 0 auto;
  padding: 14px 24px;
  display: flex; align-items: center; justify-content: space-between;
}
.page-title { font-size: 16px; font-weight: 600; }

.compare-main {
  max-width: 1400px; margin: 0 auto; padding: 28px 24px;
  display: flex; flex-direction: column; gap: 20px;
}

.card-header-row { display: flex; align-items: center; justify-content: space-between; }
.section-title { display: flex; align-items: center; gap: 6px; font-weight: 600; font-size: 15px; }

/* Results grid */
.results-grid {
  display: grid;
  gap: 16px;
  align-items: start;
}

.result-column {
  border: 2px solid #e4e7ed;
  border-radius: 8px;
  padding: 16px;
  background: #fff;
  display: flex;
  flex-direction: column;
  gap: 12px;
  transition: border-color 0.2s;
}
.result-column.is-winner {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.15);
}

.variant-header {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f0f0;
}
.variant-meta { display: flex; gap: 6px; flex-wrap: wrap; }
.duration-badge {
  font-size: 12px; color: #909399;
}

/* Chapter / page */
.chapter-block {
  border-radius: 6px;
  padding: 8px 10px;
  background: #f8f9fa;
  border: 1px solid #e9ecef;
}
.chapter-block.diff-chapter {
  background: #fff8e6;
  border-color: #f0c27f;
}

.chapter-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 6px;
}
.chapter-title { font-weight: 600; font-size: 14px; }

.page-block { padding: 4px 0 4px 8px; border-left: 2px solid #dcdfe6; margin: 4px 0; }
.page-headline { font-size: 13px; font-weight: 500; color: #303133; margin-bottom: 2px; }
.keypoints-list {
  margin: 0; padding: 0 0 0 16px;
  font-size: 12px; color: #606266;
}
.keypoints-list li { line-height: 1.6; }
</style>

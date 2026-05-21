<template>
  <div class="page-layout">
    <!-- Header -->
    <header class="page-header">
      <div class="header-inner">
        <div class="logo">
          <el-icon size="28" color="#1565C0"><Promotion /></el-icon>
          <span>PPT 智能生成系统</span>
        </div>
        <el-button type="primary" :icon="Plus" @click="$router.push('/projects/new')">
          新建项目
        </el-button>
      </div>
    </header>

    <!-- Main -->
    <main class="page-main">
      <!-- 加载中 -->
      <div v-if="loading" class="center-box">
        <el-skeleton :rows="3" animated />
      </div>

      <!-- 空状态 -->
      <div v-else-if="projects.length === 0" class="center-box">
        <el-empty description="还没有项目，点击「新建项目」开始">
          <el-button type="primary" @click="$router.push('/projects/new')">新建项目</el-button>
        </el-empty>
      </div>

      <!-- 项目卡片列表 -->
      <div v-else>
        <div class="cards-grid">
          <el-card
            v-for="p in projects"
            :key="p.projectId"
            class="project-card"
            shadow="hover"
            @click="$router.push(`/projects/${p.projectId}`)"
          >
            <div class="card-top">
              <el-tag :type="statusTagType(p.status)" size="small">{{ statusLabel(p.status) }}</el-tag>
              <el-dropdown @click.stop>
                <el-icon class="more-icon"><MoreFilled /></el-icon>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item @click.stop="handleDelete(p)">
                      <el-icon><Delete /></el-icon> 删除
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
            <h3 class="card-title">{{ p.title }}</h3>
            <div class="card-meta">
              <span v-if="p.modelProvider">{{ p.modelProvider }}</span>
              <el-divider direction="vertical" v-if="p.modelProvider && p.promptStrategy" />
              <span v-if="p.promptStrategy">{{ p.promptStrategy }}</span>
            </div>
            <div class="card-time">{{ formatDate(p.createdAt) }}</div>
          </el-card>
        </div>

        <!-- 分页 -->
        <div class="pagination-wrap">
          <el-pagination
            v-model:current-page="currentPage"
            :page-size="pageSize"
            :total="total"
            layout="prev, pager, next"
            @current-change="loadProjects"
          />
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { listProjects, deleteProject } from '../api'

const loading = ref(false)
const projects = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = 12

async function loadProjects(page = currentPage.value) {
  loading.value = true
  try {
    const res = await listProjects(page - 1, pageSize)
    projects.value = res.data?.items || []
    total.value = res.data?.total || 0
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

async function handleDelete(p) {
  try {
    await ElMessageBox.confirm(`确认删除「${p.title}」？`, '提示', { type: 'warning' })
    await deleteProject(p.projectId)
    ElMessage.success('已删除')
    loadProjects()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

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

function formatDate(d) {
  if (!d) return ''
  return new Date(d).toLocaleString('zh-CN', { hour12: false })
}

onMounted(() => loadProjects())
</script>

<style scoped>
.page-layout { min-height: 100vh; background: #f5f7fa; }

.page-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  position: sticky; top: 0; z-index: 100;
}
.header-inner {
  max-width: 1200px; margin: 0 auto;
  padding: 14px 24px;
  display: flex; align-items: center; justify-content: space-between;
}
.logo { display: flex; align-items: center; gap: 10px; font-size: 18px; font-weight: 600; color: #1565C0; }

.page-main { max-width: 1200px; margin: 0 auto; padding: 32px 24px; }

.center-box { display: flex; justify-content: center; padding: 80px 0; }

.cards-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 20px;
}

.project-card { cursor: pointer; transition: transform 0.15s; }
.project-card:hover { transform: translateY(-2px); }

.card-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.more-icon { cursor: pointer; color: #909399; font-size: 18px; }

.card-title { font-size: 16px; font-weight: 600; color: #303133; margin-bottom: 10px;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.card-meta { font-size: 12px; color: #909399; margin-bottom: 8px; }

.card-time { font-size: 12px; color: #c0c4cc; }

.pagination-wrap { display: flex; justify-content: center; margin-top: 32px; }
</style>

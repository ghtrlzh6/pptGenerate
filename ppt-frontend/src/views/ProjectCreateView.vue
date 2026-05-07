<template>
  <div class="page-layout">
    <header class="page-header">
      <div class="header-inner">
        <el-button :icon="ArrowLeft" text @click="$router.push('/')">返回列表</el-button>
        <span class="page-title">新建 PPT 项目</span>
        <span></span>
      </div>
    </header>

    <main class="form-main">
      <el-card class="form-card">
        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
        >
          <el-form-item label="项目标题" prop="title">
            <el-input v-model="form.title" placeholder="例：人工智能在医疗领域的应用" maxlength="255" show-word-limit />
          </el-form-item>

          <el-form-item label="输入类型" prop="sourceType">
            <el-radio-group v-model="form.sourceType">
              <el-radio value="TOPIC">简短主题</el-radio>
              <el-radio value="DOCUMENT">长文档</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="主题描述 / 文档内容" prop="sourceText">
            <el-input
              v-model="form.sourceText"
              type="textarea"
              :rows="form.sourceType === 'DOCUMENT' ? 10 : 4"
              :placeholder="form.sourceType === 'TOPIC'
                ? '描述你的 PPT 主题，例：探讨 AI 在影像诊断、药物研发、手术机器人三大方向的现状与挑战'
                : '粘贴完整文档内容...'"
            />
          </el-form-item>

          <el-row :gutter="24">
            <el-col :span="12">
              <el-form-item label="目标受众">
                <el-input v-model="form.targetAudience" placeholder="例：企业管理层、技术团队" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="目标页数">
                <el-input-number v-model="form.targetPageCount" :min="5" :max="40" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="24">
            <el-col :span="8">
              <el-form-item label="语言">
                <el-select v-model="form.language" style="width:100%">
                  <el-option label="中文" value="ZH" />
                  <el-option label="English" value="EN" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="AI 模型">
                <el-select v-model="form.modelConfig.provider" style="width:100%">
                  <el-option label="DeepSeek" value="DEEPSEEK" />
                  <el-option label="Qwen" value="QWEN" />
                  <el-option label="GLM" value="GLM" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="8">
              <el-form-item label="Prompt 策略">
                <el-select v-model="form.promptStrategy" style="width:100%">
                  <el-option label="思维链 (CoT)" value="COT" />
                  <el-option label="少样本 (Few-Shot)" value="FEW_SHOT" />
                  <el-option label="CoT + Few-Shot" value="COT_FEW_SHOT" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <!-- 高级选项 -->
          <el-collapse>
            <el-collapse-item title="高级选项" name="advanced">
              <el-row :gutter="24">
                <el-col :span="12">
                  <el-form-item label="模型版本">
                    <el-input v-model="form.modelConfig.modelId" placeholder="例：deepseek-chat" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="Temperature">
                    <el-slider v-model="form.modelConfig.temperature" :min="0" :max="1" :step="0.05" show-input />
                  </el-form-item>
                </el-col>
              </el-row>
            </el-collapse-item>
          </el-collapse>

          <div class="form-actions">
            <el-button @click="$router.push('/')">取消</el-button>
            <el-button type="primary" :loading="submitting" @click="handleSubmit">
              创建并开始生成
            </el-button>
          </div>
        </el-form>
      </el-card>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { createProject, triggerGenerate } from '../api'

const router = useRouter()
const formRef = ref()
const submitting = ref(false)

const form = reactive({
  title: '',
  sourceType: 'TOPIC',
  sourceText: '',
  targetAudience: '',
  targetPageCount: 15,
  language: 'ZH',
  promptStrategy: 'COT',
  modelConfig: {
    provider: 'DEEPSEEK',
    modelId: 'deepseek-chat',
    temperature: 0.7
  }
})

const rules = {
  title: [{ required: true, message: '请输入项目标题', trigger: 'blur' }],
  sourceType: [{ required: true }],
  sourceText: [{ required: true, message: '请输入主题描述或文档内容', trigger: 'blur' }]
}

async function handleSubmit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    const createRes = await createProject(form)
    const projectId = createRes.data.projectId
    // 立即触发大纲生成
    await triggerGenerate(projectId, {
      promptStrategy: form.promptStrategy,
      modelProvider: form.modelConfig.provider
    })
    ElMessage.success('项目已创建，正在生成大纲...')
    router.push(`/projects/${projectId}`)
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.page-layout { min-height: 100vh; background: #f5f7fa; }

.page-header {
  background: #fff;
  border-bottom: 1px solid #e4e7ed;
  position: sticky; top: 0; z-index: 100;
}
.header-inner {
  max-width: 860px; margin: 0 auto;
  padding: 14px 24px;
  display: flex; align-items: center; justify-content: space-between;
}
.page-title { font-size: 16px; font-weight: 600; }

.form-main { max-width: 860px; margin: 0 auto; padding: 40px 24px; }
.form-card { border-radius: 12px; }

.form-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px; }
</style>

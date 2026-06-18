import axios from 'axios'

const api = axios.create({
  baseURL: '/api/v1',
  timeout: 60000
})

api.interceptors.response.use(
  res => res.data,
  err => {
    const msg = err.response?.data?.message || err.message || '请求失败'
    return Promise.reject(new Error(msg))
  }
)

// ---- Projects ----

export function listProjects(page = 0, size = 10) {
  return api.get('/projects', { params: { page, size } })
}

export function getProject(projectId) {
  return api.get(`/projects/${projectId}`)
}

export function createProject(data) {
  return api.post('/projects', data)
}

export function deleteProject(projectId) {
  return api.delete(`/projects/${projectId}`)
}

export function exportProject(projectId, format = 'JSON') {
  return api.get(`/projects/${projectId}/export`, { params: { format } })
}

// ---- Outline Generation ----

export function triggerGenerate(projectId, data = {}) {
  return api.post(`/projects/${projectId}/outlines/generate`, data)
}

export function getOutline(projectId) {
  return api.get(`/projects/${projectId}/outlines`)
}

export function updateOutline(projectId, outline) {
  return api.put(`/projects/${projectId}/outlines`, outline)
}

// ---- PPTX Download ----

export function downloadPptxUrl(projectId, theme = 'BLUE_BUSINESS') {
  return `/api/v1/projects/${projectId}/download/ppt?theme=${theme}`
}

export async function downloadPptx(projectId, theme = 'BLUE_BUSINESS') {
  const resp = await axios.get(`/api/v1/projects/${projectId}/download/ppt`, {
    params: { theme },
    responseType: 'blob',
    timeout: 120000
  })
  const url = URL.createObjectURL(resp.data)
  const a = document.createElement('a')
  a.href = url
  a.download = `ppt-${projectId}.pptx`
  a.click()
  URL.revokeObjectURL(url)
}

export function previewPptx(projectId, theme = 'BLUE_BUSINESS') {
  return api.get(`/projects/${projectId}/preview/ppt`, {
    params: { theme },
    timeout: 120000
  })
}

// ---- Comparison ----

export function compareOutlines(projectId, variants) {
  return api.post('/outlines/compare', { projectId, variants })
}

export function getComparison(comparisonId) {
  return api.get(`/outlines/comparisons/${comparisonId}`)
}

export function applyComparison(comparisonId, modelId) {
  return api.post(`/outlines/comparisons/${comparisonId}/apply`, { modelId })
}

// ---- Knowledge Documents ----

export function listKnowledgeDocs(projectId, scope) {
  return api.get('/knowledge/documents', { params: { projectId, scope } })
}

export function deleteKnowledgeDoc(docId) {
  return api.delete(`/knowledge/documents/${docId}`)
}

export function retryIndexDoc(docId) {
  return api.post(`/knowledge/documents/${docId}/retry`)
}

// ---- Document Parsing ----

export function parseDocument(file) {
  const formData = new FormData()
  formData.append('file', file)
  return api.post('/projects/parse-document', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 30000
  })
}

// ---- Content Enrichment ----

export function triggerEnrich(projectId, modelId) {
  return api.post('/content/enrich', { projectId, modelId })
}

export function getEnrichStatus(jobId) {
  return api.get('/content/enrich/status', { params: { jobId } })
}


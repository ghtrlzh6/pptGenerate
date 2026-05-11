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

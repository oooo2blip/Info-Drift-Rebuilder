import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

export const fragmentApi = {
  getAll: () => api.get('/fragments'),
  getById: (id) => api.get(`/fragments/${id}`),
  create: (data) => api.post('/fragments', data),
  delete: (id) => api.delete(`/fragments/${id}`),
  increaseWeight: (id) => api.post(`/fragments/${id}/increase-weight`),
  decreaseWeight: (id) => api.post(`/fragments/${id}/decrease-weight`),
  disable: (id) => api.post(`/fragments/${id}/disable`),
  enable: (id) => api.post(`/fragments/${id}/enable`)
}

export const driftApi = {
  getStatus: () => api.get('/drift/status'),
  start: () => api.post('/drift/start'),
  pause: () => api.post('/drift/pause'),
  trigger: () => api.post('/drift/trigger'),
  getRecent: () => api.get('/drift/recent')
}

export const evolutionApi = {
  getLogs: () => api.get('/logs'),
  getRecentLogs: (limit) => api.get('/logs/recent', { params: { limit } }),
  getRelationsByChild: (childId) => api.get(`/relations/child/${childId}`),
  getRelationsByParent: (parentId) => api.get(`/relations/parent/${parentId}`)
}

export default api

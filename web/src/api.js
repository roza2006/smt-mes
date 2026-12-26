import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 15000
})

export const getDashboard = () => api.get('/dashboard/overview')
export const getWorkOrders = () => api.get('/workorders')
export const getWorkOrder = (id) => api.get(`/workorders/${id}`)
export const getBoards = () => api.get('/trace/boards')
export const getBatches = () => api.get('/trace/batches')
export const getTrace = (sn) => api.get(`/trace/${encodeURIComponent(sn)}`)
export const getRecall = (batch) => api.get('/trace/recall', { params: { batch } })
export const getQuality = () => api.get('/quality/overview')
export const getQualityDefects = () => api.get('/quality/defects')
export const getPerformance = () => api.get('/performance')
export const getEquipment = () => api.get('/equipment')
export const getMaterials = () => api.get('/materials')
export const getMaterialSetups = () => api.get('/material-setups')
export const getWorkers = () => api.get('/workers')

export default api

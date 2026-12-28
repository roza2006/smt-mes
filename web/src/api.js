import axios from 'axios'
import { authState, clearAuth } from './auth'

const api = axios.create({
  baseURL: '/api',
  timeout: 15000
})

// 每个请求自动附带登录令牌
api.interceptors.request.use((config) => {
  if (authState.token) {
    config.headers = config.headers || {}
    config.headers.Authorization = `Bearer ${authState.token}`
  }
  return config
})

// 令牌过期/被停用后统一退出到登录页；登录接口自身的 401 不触发整页刷新
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status
    const url = error.config?.url || ''
    const isLoginAttempt = url.includes('/auth/login') || url.includes('/auth/employee-login')
    if (status === 401 && !isLoginAttempt) {
      clearAuth()
      if (typeof window !== 'undefined') {
        window.location.reload()
      }
    }
    return Promise.reject(error)
  }
)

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

// 订阅后端 SSE 实时事件；返回取消订阅函数
export function subscribeUpdates(onMessage) {
  // 自动化截图/测试时可用 ?nosse=1 关闭长连接，避免无头浏览器一直等待
  if (typeof window !== 'undefined' && new URLSearchParams(window.location.search).has('nosse')) {
    return () => {}
  }
  const token = authState.token
  const source = new EventSource(token ? `/api/events?token=${encodeURIComponent(token)}` : '/api/events')
  const handler = (event) => {
    try {
      onMessage(JSON.parse(event.data))
    } catch (e) {
      // 忽略格式异常的事件
    }
  }
  source.addEventListener('update', handler)
  return () => {
    source.removeEventListener('update', handler)
    source.close()
  }
}

export default api

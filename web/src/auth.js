import { reactive } from 'vue'

const STORAGE_KEY = 'smtmes_auth'

function readStored() {
  if (typeof window === 'undefined') return null
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    return raw ? JSON.parse(raw) : null
  } catch (e) {
    return null
  }
}

const stored = readStored()

export const authState = reactive({
  token: stored?.token || '',
  user: stored?.user || null
})

export const ROLE_LABELS = {
  ADMIN: '管理员',
  QUALITY: '质量',
  OPERATOR: '操作工'
}

export function setAuth(token, user) {
  authState.token = token || ''
  authState.user = user || null
  if (typeof window !== 'undefined') {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify({
      token: authState.token,
      user: authState.user
    }))
  }
}

export function clearAuth() {
  authState.token = ''
  authState.user = null
  if (typeof window !== 'undefined') {
    window.localStorage.removeItem(STORAGE_KEY)
  }
}

export function roleLabel(role) {
  return ROLE_LABELS[role] || role || '未知'
}

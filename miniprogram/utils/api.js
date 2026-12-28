const TOKEN_KEY = 'smt_token'
const USER_KEY = 'smt_user'
let redirecting = false

function getToken() {
  return wx.getStorageSync(TOKEN_KEY) || ''
}

function getUser() {
  return wx.getStorageSync(USER_KEY) || null
}

function setAuth(token, user) {
  wx.setStorageSync(TOKEN_KEY, token || '')
  wx.setStorageSync(USER_KEY, user || null)
}

function clearAuth() {
  wx.removeStorageSync(TOKEN_KEY)
  wx.removeStorageSync(USER_KEY)
}

function redirectToLogin() {
  if (redirecting) return
  redirecting = true
  wx.reLaunch({
    url: '/pages/login/login',
    complete: () => {
      setTimeout(() => { redirecting = false }, 800)
    }
  })
}

function request(path, method, data) {
  const app = getApp()
  const token = getToken()
  const isAuthPath = path.indexOf('/auth/') === 0
  if (!token && !isAuthPath) {
    redirectToLogin()
    return Promise.reject(new Error('未登录'))
  }
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.apiBase + path,
      method: method || 'GET',
      data: data || {},
      header: Object.assign(
        { 'content-type': 'application/json' },
        token ? { Authorization: 'Bearer ' + token } : {}
      ),
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(res.data)
        } else {
          const message = (res.data && res.data.message) || ('HTTP ' + res.statusCode)
          if (res.statusCode === 401 && !isAuthPath) {
            clearAuth()
            redirectToLogin()
          }
          reject(new Error(message))
        }
      },
      fail: (err) => reject(new Error((err && (err.errMsg || err.message)) || '网络请求失败'))
    })
  })
}

module.exports = {
  request,
  get: (path) => request(path, 'GET'),
  post: (path, data) => request(path, 'POST', data),
  getToken,
  getUser,
  setAuth,
  clearAuth
}

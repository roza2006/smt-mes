const api = require('../../utils/api')

Page({
  data: {
    workerNo: '',
    password: '',
    loading: false,
    error: '',
    apiBase: '',
    showApiBase: false
  },

  onLoad() {
    const app = getApp()
    this.setData({ apiBase: (app && app.globalData && app.globalData.apiBase) || '' })
    if (api.getToken() && api.getUser()) {
      wx.reLaunch({ url: '/pages/index/index' })
    }
  },

  onWorkerInput(e) {
    this.setData({ workerNo: e.detail.value, error: '', showApiBase: false })
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value, error: '', showApiBase: false })
  },

  async submit() {
    if (this.data.loading) return
    const workerNo = this.data.workerNo.trim()
    if (!workerNo || !this.data.password) {
      this.setData({ error: '请输入工号和密码' })
      return
    }
    this.setData({ loading: true, error: '' })
    try {
      const res = await api.post('/auth/employee-login', {
        workerNo,
        password: this.data.password
      })
      if (res.success) {
        api.setAuth(res.token, res.user)
        wx.showToast({ title: '已绑定当前员工', icon: 'success' })
        setTimeout(() => {
          wx.reLaunch({ url: '/pages/index/index' })
        }, 350)
      } else {
        this.setData({ error: res.message || '登录失败' })
      }
    } catch (e) {
      const message = e.message || ''
      const networkError = /request:fail|timeout|network|ERR_/i.test(message)
      this.setData({
        error: networkError
          ? '连接不到后端服务，请确认手机和电脑在同一 Wi-Fi，且电脑端后端已启动'
          : (message || '工号或密码错误'),
        showApiBase: networkError
      })
    } finally {
      this.setData({ loading: false })
    }
  }
})

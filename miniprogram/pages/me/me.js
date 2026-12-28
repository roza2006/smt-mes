const api = require('../../utils/api')

const ROLE_LABELS = {
  ADMIN: '管理员',
  QUALITY: '质量',
  OPERATOR: '操作工'
}

Page({
  data: {
    user: {},
    roleText: '',
    rows: [],
    totalOutput: 0,
    avgFpy: '0.00',
    loading: false,
    attendance: {
      bound: false,
      open: null,
      sessions: [],
      todayHours: 0,
      shift: '',
      workerName: '',
      workerNo: ''
    }
  },

  onShow() {
    const user = api.getUser() || {}
    this.setData({
      user,
      roleText: ROLE_LABELS[user.role] || user.role || '现场员工'
    })
    this.load()
    this.loadAttendance()
  },

  async load() {
    this.setData({ loading: true })
    try {
      const data = await api.get('/mini/performance')
      const rows = data || []
      let output = 0
      let weighted = 0
      rows.forEach(r => {
        const qty = Number(r.outputQty || 0)
        output += qty
        weighted += qty * Number(r.fpy || 0)
      })
      this.setData({
        rows,
        totalOutput: output,
        avgFpy: output > 0 ? (weighted / output).toFixed(2) : '0.00'
      })
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  async loadAttendance() {
    try {
      const data = await api.get('/attendance/me')
      this.setData({ attendance: data || this.data.attendance })
    } catch (e) {
      // 考勤卡片加载失败不影响绩效展示
    }
  },

  async clockIn() {
    try {
      const data = await api.post('/attendance/clock-in')
      wx.showToast({ title: data.message || '上班打卡成功', icon: 'none' })
      await this.loadAttendance()
    } catch (e) {
      wx.showToast({ title: e.message || '上班打卡失败', icon: 'none' })
    }
  },

  async clockOut() {
    try {
      const data = await api.post('/attendance/clock-out')
      wx.showToast({ title: data.message || '下班打卡成功', icon: 'none' })
      await this.loadAttendance()
      await this.load()
    } catch (e) {
      wx.showToast({ title: e.message || '下班打卡失败', icon: 'none' })
    }
  },

  logout() {
    wx.showModal({
      title: '退出当前员工',
      content: '退出后需要重新输入工号和密码，确定继续吗？',
      success: (res) => {
        if (!res.confirm) return
        api.clearAuth()
        wx.reLaunch({ url: '/pages/login/login' })
      }
    })
  }
})

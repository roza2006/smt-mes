const api = require('../../utils/api')

Page({
  data: {
    inputSn: '',
    currentUser: null,
    workOrders: [],
    pendingDefects: [],
    loading: false
  },

  onShow() {
    this.setData({ currentUser: api.getUser() || null })
    this.loadTasks()
  },

  async loadTasks() {
    this.setData({ loading: true })
    try {
      const data = await api.get('/mini/tasks')
      this.setData({
        workOrders: data.workOrders || [],
        pendingDefects: data.pendingDefects || []
      })
    } catch (e) {
      wx.showToast({ title: '后端未连接', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  onInput(e) {
    this.setData({ inputSn: e.detail.value })
  },

  scanTrace() {
    wx.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        this.gotoTrace(res.result)
      },
      fail: () => {
        wx.showToast({ title: '扫码未成功，请手动输入板码', icon: 'none' })
      }
    })
  },

  gotoTrace(sn) {
    if (!sn) {
      wx.showToast({ title: '请输入板码', icon: 'none' })
      return
    }
    wx.navigateTo({ url: '/pages/trace/trace?sn=' + encodeURIComponent(sn) })
  },

  submitInput() {
    this.gotoTrace(this.data.inputSn.trim())
  },

  goStation() {
    wx.navigateTo({ url: '/pages/station/station' })
  },

  goDefect() {
    wx.navigateTo({ url: '/pages/defect/defect' })
  },

  goRework() {
    wx.navigateTo({ url: '/pages/rework/rework' })
  },

  goProcess() {
    wx.navigateTo({ url: '/pages/process/process' })
  },

  goOrders() {
    wx.switchTab({ url: '/pages/orders/orders' })
  }
})

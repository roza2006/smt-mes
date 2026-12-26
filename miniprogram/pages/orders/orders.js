const api = require('../../utils/api')

Page({
  data: {
    orders: [],
    loading: false
  },

  onShow() {
    this.load()
  },

  async load() {
    this.setData({ loading: true })
    try {
      const data = await api.get('/workorders')
      this.setData({ orders: data || [] })
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  openDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/trace/trace?orderId=' + id })
  },

  goTrace(e) {
    const sn = e.currentTarget.dataset.sn
    wx.navigateTo({ url: '/pages/trace/trace?sn=' + encodeURIComponent(sn) })
  }
})

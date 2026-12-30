const api = require('../../utils/api')

Page({
  data: {
    orders: [],
    currentUser: null,
    canReport: false,
    loading: false
  },

  onShow() {
    const user = api.getUser() || null
    this.setData({
      currentUser: user,
      canReport: Boolean(user && user.workerNo && ['ADMIN', 'OPERATOR'].indexOf(user.role) !== -1)
    })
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
  },

  goStation(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/station/station?orderId=' + id })
  },

  reportOrder(e) {
    const id = e.currentTarget.dataset.id
    const order = this.data.orders.find(o => String(o.id) === String(id))
    if (!order) return
    if (order.productionMode === 'SCAN') {
      wx.showToast({ title: '单板扫码工单请在小程序扫码过站', icon: 'none' })
      return
    }
    const remaining = Math.max(0, Number(order.planQty || 0) - Number(order.doneQty || 0))
    wx.showModal({
      title: '工单报工 · ' + order.orderNo + (order.currentStep ? ' · ' + order.currentStep : ''),
      editable: true,
      placeholderText: '剩余 ' + remaining + ' pcs，请输入本次数量',
      success: (res) => {
        if (!res.confirm) return
        const qty = parseInt(res.content, 10)
        if (!qty || qty <= 0) {
          wx.showToast({ title: '请输入大于 0 的报工数量', icon: 'none' })
          return
        }
        this.doReport(id, qty)
      }
    })
  },

  async doReport(id, qty) {
    wx.showLoading({ title: '报工中' })
    try {
      const result = await api.post('/workorders/' + id + '/report', { qty })
      if (result.success) {
        wx.showToast({ title: '报工成功', icon: 'success' })
        this.load()
      } else {
        wx.showToast({ title: result.message || '报工失败', icon: 'none' })
      }
    } catch (e) {
      wx.showToast({ title: '报工失败，请检查登录状态', icon: 'none' })
    } finally {
      wx.hideLoading()
    }
  }
})

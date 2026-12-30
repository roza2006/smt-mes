const api = require('../../utils/api')

Page({
  data: {
    orders: [],
    orderIndex: 0,
    steps: [],
    stepIndex: 0,
    wip: null,
    boardSn: '',
    currentUser: null,
    lastResult: null,
    scanning: false,
    loading: false
  },

  onLoad(options) {
    this.pendingOrderId = options && options.orderId ? options.orderId : ''
    this.setData({ currentUser: api.getUser() || null })
    this.loadOrders()
  },

  onShow() {
    this.setData({ currentUser: api.getUser() || null })
    if (this.data.orders.length) {
      this.loadWip(this.data.orders[this.data.orderIndex].id, false)
    }
  },

  async loadOrders() {
    this.setData({ loading: true })
    try {
      const data = await api.get('/workorders')
      const orders = (data || []).filter(o => o.productionMode === 'SCAN')
      let orderIndex = 0
      if (this.pendingOrderId) {
        const pendingIndex = orders.findIndex(o => String(o.id) === String(this.pendingOrderId))
        if (pendingIndex >= 0) orderIndex = pendingIndex
      } else {
        const runningIndex = orders.findIndex(o => o.status === '生产中')
        if (runningIndex >= 0) orderIndex = runningIndex
      }
      this.setData({ orders, orderIndex })
      if (orders.length) {
        await this.loadWip(orders[orderIndex].id, true)
      }
    } catch (e) {
      wx.showToast({ title: '加载工单失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  async loadWip(workOrderId, resetStep) {
    try {
      const data = await api.get('/station/wip?workOrderId=' + workOrderId)
      const steps = data.steps || []
      let stepIndex = this.data.stepIndex
      if (resetStep || stepIndex >= steps.length) {
        stepIndex = steps.findIndex(s => Number(s.passed || 0) < Number(s.boardTotal || 0))
        if (stepIndex < 0) stepIndex = 0
      }
      const orders = this.data.orders.slice()
      if (data.order && orders[this.data.orderIndex]) {
        orders[this.data.orderIndex] = Object.assign({}, orders[this.data.orderIndex], data.order)
      }
      this.setData({ wip: data, steps, stepIndex, orders })
    } catch (e) {
      wx.showToast({ title: '加载 WIP 失败', icon: 'none' })
    }
  },

  onOrderChange(e) {
    const idx = Number(e.detail.value)
    this.setData({ orderIndex: idx, lastResult: null })
    this.loadWip(this.data.orders[idx].id, true)
  },

  onStepChange(e) {
    this.setData({ stepIndex: Number(e.detail.value), lastResult: null })
  },

  onBoardInput(e) {
    this.setData({ boardSn: e.detail.value })
  },

  scanBoard() {
    if (this.data.scanning) return
    wx.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        this.setData({ boardSn: res.result })
        this.submitScan(res.result)
      },
      fail: () => {
        wx.showToast({ title: '扫码未成功，请手动输入板码', icon: 'none' })
      }
    })
  },

  submitManual() {
    const sn = String(this.data.boardSn || '').trim()
    if (!sn) {
      wx.showToast({ title: '请输入板码', icon: 'none' })
      return
    }
    this.submitScan(sn)
  },

  async submitScan(sn) {
    const order = this.data.orders[this.data.orderIndex]
    const step = this.data.steps[this.data.stepIndex]
    if (!order || !step) {
      wx.showToast({ title: '请先选择工单和工序', icon: 'none' })
      return
    }
    if (this.data.scanning) return
    const boardSn = String(sn || '').trim().toUpperCase()
    const user = this.data.currentUser || {}
    let toastTitle = ''
    let toastIcon = 'none'
    this.setData({ scanning: true })
    wx.showLoading({ title: '过站中' })
    try {
      const data = await api.post('/station/scan', {
        workOrderId: order.id,
        boardSn,
        stepCode: step.stepCode
      })
      const result = {
        success: Boolean(data.success),
        message: data.message || (data.success ? '过站成功' : '过站失败'),
        boardSn,
        stepName: data.stepName || step.stepName,
        operator: user.displayName || '现场员工'
      }
      this.setData({ lastResult: result })
      if (data.success) {
        toastTitle = '过站成功'
        toastIcon = 'success'
        this.setData({ boardSn: '' })
        await this.loadWip(order.id, false)
      } else {
        toastTitle = '过站失败'
      }
    } catch (e) {
      this.setData({
        lastResult: {
          success: false,
          message: e.message || '过站失败',
          boardSn,
          stepName: step.stepName,
          operator: user.displayName || '现场员工'
        }
      })
      toastTitle = '过站失败'
    } finally {
      wx.hideLoading()
      this.setData({ scanning: false })
      if (toastTitle) wx.showToast({ title: toastTitle, icon: toastIcon })
    }
  }
})

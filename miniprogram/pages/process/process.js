const api = require('../../utils/api')

Page({
  data: {
    orders: [],
    orderIndex: 0,
    bomItems: [],
    bomIndex: 0,
    actualBatch: '',
    operator: '张三',
    materialResult: null,
    boardSn: 'SN-20261226-0001',
    firstEquipment: 'EQ-AOI-01',
    firstResults: ['合格', '不合格'],
    firstResultIndex: 0,
    inspector: '质检员A',
    firstMessage: ''
  },

  onShow() {
    this.loadOrders()
  },

  async loadOrders() {
    try {
      const data = await api.get('/workorders')
      const orders = data || []
      this.setData({ orders })
      if (orders.length) await this.loadBom(orders[this.data.orderIndex].id)
    } catch (e) {
      wx.showToast({ title: '加载工单失败', icon: 'none' })
    }
  },

  async loadBom(workOrderId) {
    try {
      const data = await api.get('/bom/' + workOrderId)
      const items = data || []
      const first = items[0]
      this.setData({
        bomItems: items,
        bomIndex: 0,
        actualBatch: first ? first.expectedBatchNo : ''
      })
    } catch (e) {
      wx.showToast({ title: '加载 BOM 失败', icon: 'none' })
    }
  },

  onOrderChange(e) {
    const idx = Number(e.detail.value)
    this.setData({ orderIndex: idx })
    this.loadBom(this.data.orders[idx].id)
  },

  onBomChange(e) {
    const idx = Number(e.detail.value)
    const item = this.data.bomItems[idx]
    this.setData({ bomIndex: idx, actualBatch: item ? item.expectedBatchNo : '' })
  },

  onActualBatchInput(e) { this.setData({ actualBatch: e.detail.value }) },
  onOperatorInput(e) { this.setData({ operator: e.detail.value }) },
  onBoardInput(e) { this.setData({ boardSn: e.detail.value }) },
  onFirstEquipmentInput(e) { this.setData({ firstEquipment: e.detail.value }) },
  onFirstResultChange(e) { this.setData({ firstResultIndex: Number(e.detail.value) }) },
  onInspectorInput(e) { this.setData({ inspector: e.detail.value }) },

  async checkMaterial() {
    const item = this.data.bomItems[this.data.bomIndex]
    if (!item) return
    try {
      const data = await api.post('/material-checks', {
        workOrderId: this.data.orders[this.data.orderIndex].id,
        equipmentCode: item.equipmentCode,
        slotNo: item.slotNo,
        batchNo: this.data.actualBatch,
        operator: this.data.operator
      })
      this.setData({ materialResult: data })
    } catch (e) {
      wx.showToast({ title: '核对失败', icon: 'none' })
    }
  },

  async submitFirst() {
    try {
      const data = await api.post('/first-articles', {
        workOrderId: this.data.orders[this.data.orderIndex].id,
        boardSn: this.data.boardSn,
        equipmentCode: this.data.firstEquipment,
        result: this.data.firstResults[this.data.firstResultIndex],
        inspector: this.data.inspector,
        remark: '小程序首件检验'
      })
      this.setData({ firstMessage: data.message || '' })
    } catch (e) {
      wx.showToast({ title: '提交失败', icon: 'none' })
    }
  }
})

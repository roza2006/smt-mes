const api = require('../../utils/api')

Page({
  data: {
    rows: [],
    totalOutput: 0,
    avgFpy: 0,
    loading: false
  },

  onShow() {
    this.load()
  },

  async load() {
    this.setData({ loading: true })
    try {
      const data = await api.get('/performance')
      const rows = data || []
      let output = 0
      let fpySum = 0
      let fpyCount = 0
      rows.forEach(r => {
        output += Number(r.outputQty || 0)
        if (Number(r.fpy || 0) > 0) {
          fpySum += Number(r.fpy)
          fpyCount++
        }
      })
      this.setData({
        rows,
        totalOutput: output,
        avgFpy: fpyCount ? (fpySum / fpyCount).toFixed(2) : 0
      })
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  }
})

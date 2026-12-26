const api = require('../../utils/api')

Page({
  data: {
    sn: 'SN-20261226-0003',
    inputSn: '',
    result: null,
    loading: false
  },

  onLoad(options) {
    let sn = options.sn ? decodeURIComponent(options.sn) : ''
    if (!sn) sn = 'SN-20261226-0003'
    this.setData({ sn, inputSn: sn })
    this.load()
  },

  onInput(e) {
    this.setData({ inputSn: e.detail.value })
  },

  scanTrace() {
    wx.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        this.setData({ sn: res.result, inputSn: res.result })
        this.load()
      },
      fail: () => {
        wx.showToast({ title: '扫码未成功，请手动输入板码', icon: 'none' })
      }
    })
  },

  submitInput() {
    const sn = this.data.inputSn.trim()
    if (!sn) {
      wx.showToast({ title: '请输入板码', icon: 'none' })
      return
    }
    this.setData({ sn })
    this.load()
  },

  async load() {
    this.setData({ loading: true })
    try {
      const data = await api.get('/trace/' + encodeURIComponent(this.data.sn))
      this.setData({ result: data })
    } catch (e) {
      wx.showToast({ title: '查询失败，请检查后端', icon: 'none' })
      this.setData({ result: { found: false, message: '查询失败' } })
    } finally {
      this.setData({ loading: false })
    }
  },

  goDefect() {
    wx.navigateTo({ url: '/pages/defect/defect?sn=' + encodeURIComponent(this.data.sn) })
  }
})

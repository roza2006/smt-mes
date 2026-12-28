const api = require('../../utils/api')

Page({
  data: {
    defects: [],
    current: null,
    action: '',
    operator: '孙七',
    results: ['合格', '待复检', '报废'],
    resultIndex: 0,
    loading: false
  },

  onShow() {
    const user = api.getUser() || {}
    this.setData({ operator: user.displayName || '返修员' })
    this.load()
  },

  async load() {
    this.setData({ loading: true })
    try {
      const data = await api.get('/mini/defects')
      const list = (data || []).filter(d => d.status !== '已关闭' && d.status !== '已返修' && d.status !== '已报废')
      this.setData({ defects: list })
    } catch (e) {
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  selectDefect(e) {
    const id = e.currentTarget.dataset.id
    const current = this.data.defects.find(d => String(d.id) === String(id))
    this.setData({ current })
  },

  onActionInput(e) { this.setData({ action: e.detail.value }) },
  onResultChange(e) { this.setData({ resultIndex: Number(e.detail.value) }) },

  async submit() {
    if (!this.data.current) {
      wx.showToast({ title: '先选择一条缺陷', icon: 'none' })
      return
    }
    if (!this.data.action.trim()) {
      wx.showToast({ title: '请填写返修动作', icon: 'none' })
      return
    }
    try {
      const res = await api.post('/mini/rework', {
        defectId: this.data.current.id,
        action: this.data.action,
        result: this.data.results[this.data.resultIndex]
      })
      if (res.success) {
        wx.showToast({ title: '已保存', icon: 'success' })
        this.setData({ current: null, action: '' })
        this.load()
      } else {
        wx.showToast({ title: res.message || '保存失败', icon: 'none' })
      }
    } catch (e) {
      wx.showToast({ title: '保存失败', icon: 'none' })
    }
  }
})

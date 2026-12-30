const api = require('../../utils/api')

Page({
  data: {
    boardSn: '',
    defectTypes: ['少锡', '连锡', '偏移', '立碑', '虚焊', '锡珠', '缺件', '错件', '其他'],
    defectIndex: 0,
    severities: ['一般', '严重', '致命'],
    severityIndex: 0,
    position: '',
    description: '',
    reporter: '现场员工',
    photoUrl: '',
    photoPreview: '',
    submitting: false
  },

  onLoad(options) {
    const user = api.getUser() || {}
    this.setData({ reporter: user.displayName || '现场员工' })
    if (options.sn) {
      this.setData({ boardSn: decodeURIComponent(options.sn) })
    }
  },

  scanBoard() {
    wx.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode', 'barCode'],
      success: (res) => {
        this.setData({ boardSn: String(res.result || '').trim().toUpperCase() })
        wx.showToast({ title: '板码已填入', icon: 'success' })
      },
      fail: () => {
        wx.showToast({ title: '扫码未成功，请手动输入板码', icon: 'none' })
      }
    })
  },

  onBoardInput(e) { this.setData({ boardSn: e.detail.value }) },
  onPositionInput(e) { this.setData({ position: e.detail.value }) },
  onDescriptionInput(e) { this.setData({ description: e.detail.value }) },
  onTypeChange(e) { this.setData({ defectIndex: Number(e.detail.value) }) },
  onSeverityChange(e) { this.setData({ severityIndex: Number(e.detail.value) }) },

  choosePhoto() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['camera', 'album'],
      success: (res) => {
        const path = res.tempFiles[0].tempFilePath
        this.setData({ photoPreview: path })
        this.uploadPhoto(path)
      }
    })
  },

  uploadPhoto(filePath) {
    const app = getApp()
    const token = api.getToken()
    wx.showLoading({ title: '上传中' })
    wx.uploadFile({
      url: app.globalData.apiBase + '/files/upload',
      filePath,
      name: 'file',
      header: token ? { Authorization: 'Bearer ' + token } : {},
      success: (res) => {
        if (res.statusCode === 401) {
          api.clearAuth()
          wx.reLaunch({ url: '/pages/login/login' })
          return
        }
        try {
          const data = JSON.parse(res.data)
          if (data.success) {
            this.setData({ photoUrl: data.url })
            wx.showToast({ title: '照片已上传', icon: 'success' })
          } else {
            wx.showToast({ title: data.message || '上传失败', icon: 'none' })
          }
        } catch (e) {
          wx.showToast({ title: '上传返回异常', icon: 'none' })
        }
      },
      fail: () => {
        wx.showToast({ title: '上传失败，可不传照片直接提交', icon: 'none' })
      },
      complete: () => wx.hideLoading()
    })
  },

  async submit() {
    const d = this.data
    if (!d.boardSn.trim()) {
      wx.showToast({ title: '请输入/扫码板码', icon: 'none' })
      return
    }
    this.setData({ submitting: true })
    try {
      const res = await api.post('/mini/report-defect', {
        boardSn: d.boardSn.trim().toUpperCase(),
        defectType: d.defectTypes[d.defectIndex],
        severity: d.severities[d.severityIndex],
        position: d.position,
        description: d.description,
        photoUrl: d.photoUrl
      })
      if (res.success) {
        wx.showToast({ title: '上报成功', icon: 'success' })
        setTimeout(() => wx.navigateBack(), 900)
      } else {
        wx.showToast({ title: res.message || '上报失败', icon: 'none' })
      }
    } catch (e) {
      wx.showToast({ title: '上报失败，请检查后端', icon: 'none' })
    } finally {
      this.setData({ submitting: false })
    }
  }
})

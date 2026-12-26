function request(path, method, data) {
  const app = getApp()
  return new Promise((resolve, reject) => {
    wx.request({
      url: app.globalData.apiBase + path,
      method: method || 'GET',
      data: data || {},
      header: { 'content-type': 'application/json' },
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(res.data)
        } else {
          reject(new Error('HTTP ' + res.statusCode))
        }
      },
      fail: (err) => reject(err)
    })
  })
}

module.exports = {
  request,
  get: (path) => request(path, 'GET'),
  post: (path, data) => request(path, 'POST', data)
}

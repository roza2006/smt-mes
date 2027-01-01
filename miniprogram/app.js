const { devApiBase, lanApiBase } = require('./config')

// 开发者工具模拟器走电脑本机；真机调试走 config.js 里配置的局域网地址。
function resolveApiBase() {
  try {
    const info = wx.getSystemInfoSync()
    if (info.platform === 'devtools') return devApiBase
  } catch (e) {}
  return lanApiBase
}

App({
  globalData: {
    apiBase: resolveApiBase()
  }
})

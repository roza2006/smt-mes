<template>
  <div class="login-page">
    <div class="login-grid"></div>
    <div class="login-glow glow-a"></div>
    <div class="login-glow glow-b"></div>

    <div class="login-shell">
      <section class="login-intro">
        <div class="brand">
          <div class="brand-mark">S</div>
          <div>
            <div class="brand-title">SMT MES</div>
            <div class="brand-sub">质量追溯平台</div>
          </div>
        </div>

        <div class="intro-kicker">SMT / PCBA 数字化车间</div>
        <h1>让每一块板<br />都有迹可循</h1>
        <p class="intro-desc">
          一物一码追溯、首件锁定、缺陷闭环与 3D 数字孪生，
          把车间质量数据放在同一张图上。
        </p>

        <div class="feature-list">
          <div class="feature-item">
            <span class="feature-no">01</span>
            <div>
              <div class="feature-title">质量追溯</div>
              <div class="feature-sub">单板 / 批次双向追溯，缺陷与返修全链路留痕</div>
            </div>
          </div>
          <div class="feature-item">
            <span class="feature-no">02</span>
            <div>
              <div class="feature-title">防错执行</div>
              <div class="feature-sub">上料 BOM 校验、首件检验与工单锁定</div>
            </div>
          </div>
          <div class="feature-item">
            <span class="feature-no">03</span>
            <div>
              <div class="feature-title">质量分析</div>
              <div class="feature-sub">缺陷帕累托、FPY 对比与回流焊工艺 Cp/Cpk</div>
            </div>
          </div>
          <div class="feature-item">
            <span class="feature-no">04</span>
            <div>
              <div class="feature-title">数字孪生</div>
              <div class="feature-sub">设备状态、AGV 与产线实时态势一屏掌握</div>
            </div>
          </div>
        </div>

        <div class="intro-foot">
          <span class="live-dot"></span>
          本地演示环境 · MySQL 3309 / API 8090 / Web 5180
        </div>
      </section>

      <section class="login-card">
        <div class="login-card-head">
          <div class="login-kicker">MES WORKSPACE</div>
          <h2>登录管理端</h2>
          <p>使用账号或员工工号进入系统</p>
        </div>

        <el-form label-position="top" @submit.prevent="submit">
          <el-form-item label="账号 / 工号">
            <el-input
              v-model="username"
              size="large"
              placeholder="如 admin、W001"
              autocomplete="username"
              @keyup.enter="submit"
            />
          </el-form-item>
          <el-form-item label="密码">
            <el-input
              v-model="password"
              type="password"
              show-password
              size="large"
              placeholder="请输入密码"
              autocomplete="current-password"
              @keyup.enter="submit"
            />
          </el-form-item>

          <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="login-error" />

          <el-button class="login-btn" type="primary" size="large" :loading="loading" @click="submit">
            {{ loading ? '登录中...' : '进入系统' }}
          </el-button>
        </el-form>

        <div class="demo-box">
          <div class="demo-head">
            <span>演示账号</span>
            <span class="demo-tip">点击可填入</span>
          </div>
          <button v-for="a in accounts" :key="a.username" type="button" class="demo-row" @click="fill(a)">
            <span class="demo-role">{{ a.role }}</span>
            <code>{{ a.username }} / {{ a.password }}</code>
          </button>
        </div>

        <div class="login-foot">
          登录状态保存在当前浏览器；重置演示数据不会清空登录账号。
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import api from '../api'
import { setAuth } from '../auth'

const username = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')

const accounts = [
  { role: '管理员', username: 'admin', password: 'admin123' },
  { role: '操作工', username: 'W001', password: '123456' },
  { role: '质检员', username: 'W004', password: '123456' }
]

function fill(account) {
  username.value = account.username
  password.value = account.password
  error.value = ''
}

async function submit() {
  if (!username.value.trim() || !password.value) {
    error.value = '请输入账号和密码'
    return
  }
  loading.value = true
  error.value = ''
  try {
    const { data } = await api.post('/auth/login', {
      username: username.value.trim(),
      password: password.value
    })
    if (data.success) {
      setAuth(data.token, data.user)
    } else {
      error.value = data.message || '登录失败'
    }
  } catch (e) {
    error.value = e.response?.data?.message || '账号或密码错误'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  position: relative;
  overflow: hidden;
  display: grid;
  place-items: center;
  padding: 36px;
  background:
    radial-gradient(circle at 15% 20%, rgba(20, 184, 166, 0.18), transparent 34%),
    radial-gradient(circle at 88% 78%, rgba(59, 130, 246, 0.14), transparent 34%),
    linear-gradient(135deg, #06131c 0%, #08242a 48%, #0a1f2a 100%);
}

.login-grid {
  position: absolute;
  inset: 0;
  opacity: 0.22;
  background-image:
    linear-gradient(rgba(148, 163, 184, 0.12) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.12) 1px, transparent 1px);
  background-size: 64px 64px;
  mask-image: radial-gradient(circle at center, black, transparent 78%);
}

.login-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(20px);
  pointer-events: none;
}

.glow-a {
  width: 420px;
  height: 420px;
  left: -150px;
  top: -160px;
  background: rgba(20, 184, 166, 0.14);
}

.glow-b {
  width: 520px;
  height: 520px;
  right: -220px;
  bottom: -260px;
  background: rgba(59, 130, 246, 0.12);
}

.login-shell {
  position: relative;
  z-index: 1;
  width: min(1160px, 100%);
  display: grid;
  grid-template-columns: 1.05fr 0.95fr;
  border-radius: 28px;
  overflow: hidden;
  border: 1px solid rgba(148, 163, 184, 0.2);
  box-shadow: 0 30px 90px rgba(0, 0, 0, 0.35);
  background: rgba(8, 23, 33, 0.82);
  backdrop-filter: blur(16px);
}

.login-intro {
  padding: 48px 48px 40px;
  color: #e2e8f0;
  background:
    radial-gradient(circle at 85% 10%, rgba(20, 184, 166, 0.2), transparent 30%),
    linear-gradient(160deg, rgba(6, 20, 29, 0.9), rgba(8, 47, 51, 0.72));
  display: flex;
  flex-direction: column;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 50px;
}

.brand-mark {
  width: 42px;
  height: 42px;
  border-radius: 13px;
  background: linear-gradient(135deg, #2dd4bf, #0f766e);
  color: #fff;
  display: grid;
  place-items: center;
  font-weight: 900;
  font-size: 21px;
  box-shadow: 0 8px 24px rgba(20, 184, 166, 0.3);
}

.brand-title {
  font-size: 17px;
  font-weight: 800;
  letter-spacing: 0.5px;
}

.brand-sub {
  margin-top: 3px;
  color: #94a3b8;
  font-size: 11px;
}

.intro-kicker {
  color: #5eead4;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 2px;
  margin-bottom: 16px;
}

.login-intro h1 {
  margin: 0;
  font-size: clamp(34px, 4vw, 48px);
  line-height: 1.18;
  letter-spacing: -1px;
  color: #f8fafc;
}

.intro-desc {
  margin: 22px 0 34px;
  max-width: 430px;
  color: #94a3b8;
  line-height: 1.9;
  font-size: 14px;
}

.feature-list {
  display: grid;
  gap: 16px;
  margin-top: auto;
}

.feature-item {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.feature-no {
  color: #2dd4bf;
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 1px;
  min-width: 24px;
  padding-top: 2px;
}

.feature-title {
  color: #e2e8f0;
  font-size: 14px;
  font-weight: 700;
}

.feature-sub {
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.6;
}

.intro-foot {
  margin-top: 38px;
  color: #64748b;
  font-size: 11px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.live-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.16);
}

.login-card {
  background: #fff;
  padding: 46px 44px 32px;
}

.login-kicker {
  color: #0f766e;
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 2px;
}

.login-card h2 {
  margin: 10px 0 8px;
  font-size: 28px;
  color: #0f172a;
}

.login-card-head p {
  margin: 0 0 28px;
  color: #64748b;
  font-size: 13px;
}

.login-error {
  margin-bottom: 14px;
  border-radius: 10px;
}

.login-btn {
  width: 100%;
  height: 46px;
  font-weight: 700;
  letter-spacing: 1px;
  border-radius: 11px;
  margin-top: 4px;
}

.demo-box {
  margin-top: 30px;
  padding: 16px;
  border-radius: 14px;
  background: #f8fafc;
  border: 1px solid #eef2f6;
}

.demo-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #334155;
  font-size: 12px;
  font-weight: 700;
  margin-bottom: 8px;
}

.demo-tip {
  color: #94a3b8;
  font-weight: 400;
}

.demo-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  border: 0;
  background: transparent;
  border-radius: 8px;
  cursor: pointer;
  text-align: left;
  font-family: inherit;
}

.demo-row:hover {
  background: #ecfdf5;
}

.demo-role {
  color: #64748b;
  font-size: 12px;
  width: 46px;
  flex: none;
}

.demo-row code {
  color: #0f766e;
  font-size: 12px;
  font-family: "Cascadia Code", Consolas, monospace;
}

.login-foot {
  margin-top: 20px;
  color: #94a3b8;
  font-size: 11px;
  line-height: 1.7;
}

@media (max-width: 980px) {
  .login-shell {
    grid-template-columns: 1fr;
    max-width: 562px;
  }

  .login-intro {
    padding: 30px 30px 24px;
  }

  .brand {
    margin-bottom: 26px;
  }

  .login-intro h1 {
    font-size: 34px;
  }

  .intro-desc {
    margin: 16px 0 0;
  }

  .feature-list,
  .intro-foot {
    display: none;
  }

  .login-card {
    padding: 30px 30px 24px;
  }
}

@media (max-width: 560px) {
  .login-page {
    padding: 16px;
  }

  .login-intro {
    padding: 24px 22px;
  }

  .login-card {
    padding: 24px 22px;
  }
}
</style>

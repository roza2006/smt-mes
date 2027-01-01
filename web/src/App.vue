<template>
  <Login v-if="!isLoggedIn" />
  <template v-else>
    <DigitalTwin v-if="active === 'twin'" @back="active = 'dashboard'" />
    <div v-else class="app-shell">
      <aside class="side">
        <div class="brand">
          <div class="brand-mark">S</div>
          <div class="brand-text">
            <div class="brand-title">SMT MES</div>
            <div class="brand-sub">质量追溯平台</div>
          </div>
        </div>

        <div class="menu-label">WORKSPACE</div>
        <nav class="menu" aria-label="主导航">
          <button
            v-for="item in menuItems"
            :key="item.index"
            type="button"
            class="menu-item"
            :class="{ active: active === item.index }"
            :aria-current="active === item.index ? 'page' : undefined"
            @click="active = item.index"
          >
            <span class="mi">{{ item.icon }}</span>
            <span class="menu-text">{{ item.label }}</span>
          </button>
        </nav>

        <div class="side-foot">
          <span class="dot"></span>
          <div class="side-foot-text">
            <span class="side-foot-title">本地演示环境</span>
            <span class="side-foot-sub">MES DEMO · v1.0</span>
          </div>
        </div>
      </aside>

      <div class="workspace">
        <header class="topbar">
          <div class="topbar-left">
            <div class="crumb"><span>SMT MES</span><i>/</i><span>工作台</span></div>
            <div class="top-title">PCBA 电子装配车间 MES 质量追溯与质量分析平台</div>
            <div class="top-sub">SMT 产线 · 一物一码 · 工艺 / 质量 / 追溯 / 绩效一体化</div>
          </div>
          <div class="top-right">
            <span class="demo-pill"><i></i>MES 演示中</span>
            <span class="top-date">{{ today }}</span>
            <div class="user-box">
              <div class="user-avatar">{{ initials }}</div>
              <div class="user-meta">
                <div class="user-name">{{ authState.user?.displayName || authState.user?.username }}</div>
                <div class="user-role">{{ roleText }}{{ authState.user?.workerNo ? ' · ' + authState.user.workerNo : '' }}</div>
              </div>
              <button type="button" class="logout-btn" @click="logout">退出</button>
            </div>
          </div>
        </header>
        <main class="main">
          <keep-alive>
            <component :is="currentPage" />
          </keep-alive>
        </main>
      </div>
    </div>
  </template>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import api from './api'
import { authState, clearAuth, roleLabel, setAuth } from './auth'
import Login from './components/Login.vue'
import Dashboard from './components/Dashboard.vue'
import DigitalTwin from './components/DigitalTwin.vue'
import WorkOrders from './components/WorkOrders.vue'
import StationScan from './components/StationScan.vue'
import Traceability from './components/Traceability.vue'
import BoardManagement from './components/BoardManagement.vue'
import QualityFlow from './components/QualityFlow.vue'
import Quality from './components/Quality.vue'
import Performance from './components/Performance.vue'
import BaseData from './components/BaseData.vue'
import Attendance from './components/Attendance.vue'
import UserManagement from './components/UserManagement.vue'

const active = ref(new URLSearchParams(window.location.search).get('page') || 'dashboard')

const pages = {
  dashboard: Dashboard,
  orders: WorkOrders,
  station: StationScan,
  trace: Traceability,
  boards: BoardManagement,
  process: QualityFlow,
  quality: Quality,
  performance: Performance,
  base: BaseData,
  attendance: Attendance,
  users: UserManagement
}

const menuAll = [
  { index: 'twin', icon: '◈', label: '3D 大屏' },
  { index: 'dashboard', icon: '▦', label: '车间总览' },
  { index: 'orders', icon: '▤', label: '工单执行' },
  { index: 'station', icon: '⌁', label: '过站监控' },
  { index: 'trace', icon: '⌕', label: '质量追溯' },
  { index: 'boards', icon: '▥', label: '板码管理' },
  { index: 'process', icon: '⚙', label: '防错执行' },
  { index: 'quality', icon: '◔', label: '质量分析' },
  { index: 'performance', icon: '◫', label: '工人绩效' },
  { index: 'attendance', icon: '◷', label: '考勤打卡' },
  { index: 'base', icon: '▣', label: '基础数据' },
  { index: 'users', icon: '◉', label: '用户管理' }
]

const roleMenus = {
  ADMIN: menuAll.map(m => m.index),
  QUALITY: menuAll.filter(m => m.index !== 'users').map(m => m.index),
  OPERATOR: ['twin', 'dashboard', 'orders', 'station', 'trace', 'process', 'attendance']
}

const isLoggedIn = computed(() => Boolean(authState.token && authState.user))
const allowedMenus = computed(() => roleMenus[authState.user?.role] || roleMenus.OPERATOR)
const menuItems = computed(() => menuAll.filter(item => allowedMenus.value.includes(item.index)))
const currentPage = computed(() => pages[active.value] || Dashboard)
const roleText = computed(() => roleLabel(authState.user?.role))
const initials = computed(() => (authState.user?.displayName || authState.user?.username || '?').slice(0, 1))
const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })

watch(allowedMenus, (list) => {
  if (!authState.user) return
  if (!list.includes(active.value)) {
    active.value = list.includes('dashboard') ? 'dashboard' : (list[0] || 'dashboard')
  }
}, { immediate: true })

async function logout() {
  try {
    await api.post('/auth/logout')
  } catch (e) {
    // 即使接口失败也清除本地登录状态
  }
  clearAuth()
  active.value = 'dashboard'
}

onMounted(async () => {
  if (!authState.token) return
  try {
    const { data } = await api.get('/auth/me')
    if (data.success && data.user) {
      setAuth(authState.token, data.user)
    }
  } catch (e) {
    // 401 由 api 拦截器统一处理并回到登录页
  }
})
</script>

<style scoped>
.app-shell {
  display: flex;
  min-height: 100vh;
  background: var(--paper, #f4f1ea);
  color: var(--ink, #0b0c0e);
}

.side {
  position: sticky;
  top: 0;
  flex: none;
  width: 236px;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: var(--ivory, #f4f1ea);
  background:
    radial-gradient(360px 280px at 20% 0%, rgba(46, 118, 108, 0.28), transparent 70%),
    linear-gradient(180deg, #070a0f 0%, #0a0c11 55%, #06080c 100%);
  border-right: 1px solid rgba(244, 241, 234, 0.06);
}

.brand {
  flex: none;
  height: 86px;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 22px;
  border-bottom: 1px solid rgba(244, 241, 234, 0.07);
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: var(--ivory, #f4f1ea);
  color: var(--ink, #0b0c0e);
  font-family: var(--mark, "Bahnschrift", "Noto Sans SC", sans-serif);
  font-size: 18px;
  font-weight: 700;
  line-height: 1;
}

.brand-title {
  color: var(--ivory, #f4f1ea);
  font-size: 12.5px;
  font-weight: 600;
  letter-spacing: 0.16em;
  white-space: nowrap;
}

.brand-sub {
  margin-top: 3px;
  color: rgba(244, 241, 234, 0.4);
  font-size: 10px;
  letter-spacing: 0.04em;
  white-space: nowrap;
}

.menu-label {
  flex: none;
  padding: 22px 26px 10px;
  color: rgba(244, 241, 234, 0.32);
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 8.5px;
  letter-spacing: 0.24em;
}

.menu {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 0 12px 12px;
  overflow-y: auto;
  scrollbar-width: none;
}

.menu::-webkit-scrollbar {
  display: none;
}

.menu-item {
  flex: none;
  width: 100%;
  height: 42px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 14px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: rgba(244, 241, 234, 0.62);
  font-family: inherit;
  font-size: 12.5px;
  letter-spacing: 0.02em;
  text-align: left;
  cursor: pointer;
  transition: background 0.22s ease, color 0.22s ease;
}

.menu-item:hover {
  background: rgba(244, 241, 234, 0.06);
  color: var(--ivory, #f4f1ea);
}

.menu-item.active {
  background: var(--ivory, #f4f1ea);
  color: var(--ink, #0b0c0e);
  font-weight: 600;
  box-shadow: 0 18px 34px -20px rgba(0, 0, 0, 0.85);
}

.mi {
  flex: none;
  width: 18px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: rgba(168, 231, 218, 0.75);
  font-size: 12px;
  transition: color 0.22s ease;
}

.menu-item.active .mi {
  color: var(--brand, #0e7c6b);
}

.menu-text {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.side-foot {
  flex: none;
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 16px 22px 20px;
  border-top: 1px solid rgba(244, 241, 234, 0.07);
}

.dot {
  flex: none;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-bright, #a8e7da);
  box-shadow: 0 0 0 4px rgba(168, 231, 218, 0.12);
}

.side-foot-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.side-foot-title {
  color: rgba(244, 241, 234, 0.55);
  font-size: 10.5px;
}

.side-foot-sub {
  color: rgba(244, 241, 234, 0.28);
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 8px;
  letter-spacing: 0.14em;
}

.workspace {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  min-height: 84px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 14px 30px;
  background: rgba(249, 246, 240, 0.92);
  -webkit-backdrop-filter: blur(18px);
  backdrop-filter: blur(18px);
  border-bottom: 1px solid var(--line, #e6e0d5);
}

.topbar-left {
  min-width: 0;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--muted-2, #8c877c);
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 8.5px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.crumb i {
  font-style: normal;
  opacity: 0.4;
}

.top-title {
  margin-top: 5px;
  overflow: hidden;
  color: var(--ink, #0b0c0e);
  font-family: var(--display, "Noto Sans SC", sans-serif);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: -0.01em;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.top-sub {
  margin-top: 4px;
  color: var(--muted, #6e6a60);
  font-size: 10.5px;
  letter-spacing: 0.02em;
}

.top-right {
  flex: none;
  display: flex;
  align-items: center;
  gap: 14px;
}

.demo-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 11px;
  border: 1px solid var(--line, #e6e0d5);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.45);
  color: var(--muted, #6e6a60);
  font-size: 10px;
  letter-spacing: 0.04em;
  white-space: nowrap;
}

.demo-pill i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--brand, #0e7c6b);
}

.top-date {
  color: var(--muted-2, #8c877c);
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 9.5px;
  letter-spacing: 0.06em;
  white-space: nowrap;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 9px;
  padding-left: 14px;
  border-left: 1px solid var(--line, #e6e0d5);
}

.user-avatar {
  flex: none;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--ink, #0b0c0e);
  color: var(--ivory, #f4f1ea);
  font-family: var(--mark, "Bahnschrift", "Noto Sans SC", sans-serif);
  font-size: 15px;
  font-weight: 600;
}

.user-meta {
  line-height: 1.25;
}

.user-name {
  color: var(--ink, #0b0c0e);
  font-size: 12px;
  font-weight: 600;
}

.user-role {
  margin-top: 2px;
  color: var(--muted-2, #8c877c);
  font-size: 10px;
  letter-spacing: 0.02em;
}

.logout-btn {
  margin-left: 4px;
  padding: 4px 0;
  border: none;
  border-bottom: 1px solid transparent;
  background: none;
  color: var(--muted, #6e6a60);
  font-family: inherit;
  font-size: 10.5px;
  cursor: pointer;
  transition: color 0.2s ease, border-color 0.2s ease;
}

.logout-btn:hover {
  color: var(--ink, #0b0c0e);
  border-color: var(--ink, #0b0c0e);
}

.main {
  flex: 1;
  min-width: 0;
  background: var(--paper, #f4f1ea);
}

@media (max-width: 1250px) {
  .top-date {
    display: none;
  }

  .user-meta {
    display: none;
  }
}

@media (max-width: 1000px) {
  .side {
    width: 78px;
  }

  .brand {
    justify-content: center;
    padding: 0;
  }

  .brand-text,
  .menu-label,
  .side-foot-text,
  .menu-text {
    display: none;
  }

  .menu {
    padding: 12px 10px;
  }

  .menu-item {
    justify-content: center;
    padding: 0;
  }

  .side-foot {
    justify-content: center;
    padding: 16px 0;
  }
}

@media (max-width: 720px) {
  .topbar {
    min-height: 68px;
    padding: 10px 16px;
  }

  .top-title {
    margin-top: 0;
    font-size: 13px;
  }

  .top-sub,
  .crumb,
  .demo-pill {
    display: none;
  }
}
</style>

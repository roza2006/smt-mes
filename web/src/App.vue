<template>
  <Login v-if="!isLoggedIn" />
  <template v-else>
    <DigitalTwin v-if="active === 'twin'" @back="active = 'dashboard'" />
    <el-container v-else class="app-shell">
      <el-aside width="220px" class="side">
        <div class="brand">
          <div class="brand-mark">S</div>
          <div>
            <div class="brand-title">SMT MES</div>
            <div class="brand-sub">质量追溯平台</div>
          </div>
        </div>
        <el-menu
          :default-active="active"
          class="menu"
          background-color="#0f172a"
          text-color="#cbd5e1"
          active-text-color="#5eead4"
          @select="active = $event"
        >
          <el-menu-item v-for="item in menuItems" :key="item.index" :index="item.index">
            <span class="mi">{{ item.icon }}</span> {{ item.label }}
          </el-menu-item>
        </el-menu>
        <div class="side-foot">
          <div class="dot"></div>
          <span>演示数据 · 本地部署</span>
        </div>
      </el-aside>

      <el-container>
        <el-header class="topbar">
          <div>
            <div class="top-title">PCBA 电子装配车间 MES 质量追溯与质量分析平台</div>
            <div class="top-sub">SMT 产线 · 一物一码 · 工艺/质量/追溯/绩效一体化</div>
          </div>
          <div class="top-right">
            <el-tag type="success" effect="plain">MES 演示中</el-tag>
            <span class="top-date">{{ today }}</span>
            <div class="user-box">
              <div class="user-avatar">{{ initials }}</div>
              <div class="user-meta">
                <div class="user-name">{{ authState.user?.displayName || authState.user?.username }}</div>
                <div class="user-role">{{ roleText }}{{ authState.user?.workerNo ? ' · ' + authState.user.workerNo : '' }}</div>
              </div>
              <el-button link type="danger" @click="logout">退出</el-button>
            </div>
          </div>
        </el-header>
        <el-main class="main">
          <keep-alive>
            <component :is="currentPage" />
          </keep-alive>
        </el-main>
      </el-container>
    </el-container>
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
  { index: 'station', icon: '⌁', label: '扫码过站' },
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
  min-height: 100vh;
}

.side {
  background: #0f172a;
  color: #e2e8f0;
  display: flex;
  flex-direction: column;
}

.brand {
  height: 72px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  border-bottom: 1px solid rgba(148, 163, 184, 0.15);
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: linear-gradient(135deg, #14b8a6, #0f766e);
  color: #fff;
  display: grid;
  place-items: center;
  font-weight: 800;
  font-size: 18px;
}

.brand-title {
  font-size: 15px;
  font-weight: 800;
  letter-spacing: 0.4px;
}

.brand-sub {
  color: #94a3b8;
  font-size: 11px;
  margin-top: 2px;
}

.menu {
  border-right: none;
  flex: 1;
  padding-top: 8px;
}

.menu .el-menu-item {
  height: 44px;
  line-height: 44px;
  margin: 3px 10px;
  border-radius: 8px;
}

.menu .el-menu-item.is-active {
  background: rgba(20, 184, 166, 0.14);
}

.mi {
  display: inline-block;
  width: 22px;
  color: #5eead4;
}

.side-foot {
  padding: 14px 18px;
  border-top: 1px solid rgba(148, 163, 184, 0.15);
  color: #94a3b8;
  font-size: 11px;
  display: flex;
  align-items: center;
  gap: 7px;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 3px rgba(34, 197, 94, 0.15);
}

.topbar {
  height: 72px;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  gap: 18px;
}

.top-title {
  font-size: 17px;
  font-weight: 800;
  color: #172033;
}

.top-sub {
  margin-top: 4px;
  color: #6b7280;
  font-size: 12px;
}

.top-right {
  display: flex;
  align-items: center;
  gap: 14px;
  flex: none;
}

.top-date {
  color: #6b7280;
  font-size: 12px;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 9px;
  padding-left: 14px;
  border-left: 1px solid #e5e7eb;
}

.user-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-weight: 800;
  font-size: 14px;
  background: linear-gradient(135deg, #14b8a6, #0f766e);
}

.user-meta {
  line-height: 1.25;
}

.user-name {
  color: #172033;
  font-size: 13px;
  font-weight: 700;
}

.user-role {
  color: #94a3b8;
  font-size: 11px;
  margin-top: 2px;
}

.main {
  padding: 0;
  background: #f4f6f9;
  overflow: auto;
}

@media (max-width: 1250px) {
  .top-date {
    display: none;
  }

  .user-meta {
    display: none;
  }
}
</style>

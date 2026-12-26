<template>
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
        <el-menu-item index="twin"><span class="mi">◈</span> 3D 大屏</el-menu-item>
        <el-menu-item index="dashboard"><span class="mi">▦</span> 车间总览</el-menu-item>
        <el-menu-item index="orders"><span class="mi">▤</span> 工单执行</el-menu-item>
        <el-menu-item index="trace"><span class="mi">⌕</span> 质量追溯</el-menu-item>
        <el-menu-item index="process"><span class="mi">⚙</span> 防错执行</el-menu-item>
        <el-menu-item index="quality"><span class="mi">◔</span> 质量分析</el-menu-item>
        <el-menu-item index="performance"><span class="mi">◫</span> 工人绩效</el-menu-item>
        <el-menu-item index="base"><span class="mi">▣</span> 基础数据</el-menu-item>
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

<script setup>
import { computed, ref } from 'vue'
import Dashboard from './components/Dashboard.vue'
import DigitalTwin from './components/DigitalTwin.vue'
import WorkOrders from './components/WorkOrders.vue'
import Traceability from './components/Traceability.vue'
import QualityFlow from './components/QualityFlow.vue'
import Quality from './components/Quality.vue'
import Performance from './components/Performance.vue'
import BaseData from './components/BaseData.vue'

const active = ref(new URLSearchParams(window.location.search).get('page') || 'dashboard')
const pages = { dashboard: Dashboard, orders: WorkOrders, trace: Traceability, process: QualityFlow, quality: Quality, performance: Performance, base: BaseData }
const currentPage = computed(() => pages[active.value] || Dashboard)
const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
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
}

.top-date {
  color: #6b7280;
  font-size: 12px;
}

.main {
  padding: 0;
  background: #f4f6f9;
  overflow: auto;
}
</style>

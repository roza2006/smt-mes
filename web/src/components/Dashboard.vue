<template>
  <div class="page" v-loading="loading">
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="label">工单计划数</div>
        <div class="value">{{ kpis.planQty || 0 }}<span class="unit">pcs</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">已完成数</div>
        <div class="value">{{ kpis.doneQty || 0 }}<span class="unit">pcs</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">平均 FPY</div>
        <div class="value">{{ kpis.avgFpy || 0 }}<span class="unit">%</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">待处理质量异常</div>
        <div class="value">{{ kpis.openDefects || 0 }}<span class="unit">条</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">报警设备</div>
        <div class="value">{{ kpis.alarmEquipment || 0 }}<span class="unit">台</span></div>
      </div>
    </div>

    <el-card style="margin-bottom:14px">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>车间数字孪生总览 <span class="muted" style="font-weight:400">· 点击设备或左侧列表查看</span></span>
          <el-tag size="small" effect="plain">SMT-1 线</el-tag>
        </div>
      </template>
      <SmtLine3D :machines="equipment" :kpis="kpis" :work-orders="workOrders" :defects="defects" />
    </el-card>

    <div class="dash-row">
      <el-card>
        <template #header>实时质量报警</template>
        <div class="alert-list">
          <div v-for="(a, idx) in alerts" :key="idx" class="alert-item">
            <div class="alert-title">{{ a.type }} · {{ a.equipmentName }}</div>
            <div class="alert-desc">{{ a.message }}</div>
            <div class="muted">{{ a.time }}</div>
          </div>
          <el-empty v-if="alerts.length === 0" description="暂无报警" :image-size="60" />
        </div>
      </el-card>

      <el-card>
        <template #header>工单执行进度</template>
        <el-table :data="workOrders" size="small" max-height="330">
          <el-table-column prop="orderNo" label="工单号" min-width="150" />
          <el-table-column prop="productName" label="产品" min-width="150" />
          <el-table-column label="进度" min-width="150">
            <template #default="{ row }">
              <el-progress :percentage="percent(row)" :stroke-width="8" :show-text="false" />
              <span class="muted">{{ row.doneQty }}/{{ row.planQty }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="currentStep" label="当前工序" width="100" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="statusType(row.status)">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>

    <el-card style="margin-top:14px">
      <template #header>质量异常明细</template>
      <el-table :data="defects.slice(0, 8)" size="small">
        <el-table-column prop="boardSn" label="板码" min-width="160" />
        <el-table-column prop="defectType" label="缺陷" width="80" />
        <el-table-column prop="severity" label="等级" width="70" />
        <el-table-column prop="position" label="位置" width="70" />
        <el-table-column prop="description" label="描述" min-width="260" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="defectType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { getDashboard } from '../api'
import SmtLine3D from './SmtLine3D.vue'

const loading = ref(false)
const overview = ref({})

const kpis = computed(() => overview.value.kpis || {})
const equipment = computed(() => overview.value.equipment || [])
const workOrders = computed(() => overview.value.workOrders || [])
const alerts = computed(() => overview.value.alerts || [])
const defects = computed(() => overview.value.defects || [])

function percent(row) {
  const plan = Number(row.planQty || 0)
  if (!plan) return 0
  return Math.min(100, Math.round((Number(row.doneQty || 0) / plan) * 100))
}

function statusType(s) {
  if (s === '生产中') return 'success'
  if (s === '已排产') return 'warning'
  if (s === '已完工') return 'info'
  return 'info'
}

function defectType(s) {
  if (s === '待处理') return 'danger'
  if (s === '返修中') return 'warning'
  if (s === '已返修') return 'success'
  return 'info'
}

async function load() {
  loading.value = true
  try {
    const { data } = await getDashboard()
    overview.value = data
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

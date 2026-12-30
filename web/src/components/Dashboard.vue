<template>
  <div class="page" v-loading="loading">
    <PageHeader title="车间总览" subtitle="SMT-1 线 · 一物一码 · 工艺 / 质量 / 追溯 / 绩效一体化" icon="▦">
      <el-tag size="small" effect="dark" type="success" round>实时刷新</el-tag>
    </PageHeader>

    <div class="kpi-grid">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label" title="全部工单计划数量合计">工单计划数</div>
        <div class="value">{{ kpis.planQty || 0 }}<span class="unit">pcs</span></div>
        <div class="kpi-hint">全部工单汇总</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label" title="全部工单完成数量合计">已完成数</div>
        <div class="value">{{ kpis.doneQty || 0 }}<span class="unit">pcs</span></div>
        <div class="kpi-hint">全部工单汇总</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label" title="有产出工单 FPY 的简单平均，非产量加权">平均 FPY</div>
        <div class="value">{{ kpis.avgFpy || 0 }}<span class="unit">%</span></div>
        <div class="kpi-hint">工单简单平均</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-red">
        <div class="label" title="未关闭、未返修、未报废的缺陷（含待处理和返修中）">未闭环质量异常</div>
        <div class="value">{{ kpis.openDefects || 0 }}<span class="unit">条</span></div>
        <div class="kpi-hint">含待处理 / 返修中</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label" title="设备状态为 ALARM 的数量">报警设备</div>
        <div class="value">{{ kpis.alarmEquipment || 0 }}<span class="unit">台</span></div>
        <div class="kpi-hint">状态 ALARM</div>
      </div>
    </div>

    <el-card style="margin-bottom:14px">
      <template #header>
        <div class="card-title-row">
          <span>车间数字孪生总览 <span class="muted" style="font-weight:400">· 点击设备或左侧列表查看</span></span>
          <el-tag size="small" effect="plain">SMT-1 线</el-tag>
        </div>
      </template>
      <SmtLine3D :machines="equipment" :kpis="kpis" :work-orders="workOrders" :defects="defects" />
    </el-card>

    <div class="dash-row">
      <el-card>
        <template #header>
          <div class="card-title-row">
            <span>实时质量报警</span>
            <el-tag size="small" type="danger" effect="plain">{{ alerts.length }} 条</el-tag>
          </div>
        </template>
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
        <template #header>
          <div class="card-title-row">
            <span>工单执行进度</span>
            <el-tag size="small" effect="plain">{{ workOrders.length }} 个</el-tag>
          </div>
        </template>
        <el-table :data="workOrders" size="small" max-height="330" stripe>
          <el-table-column prop="orderNo" label="工单号" min-width="150" />
          <el-table-column prop="productName" label="产品" min-width="150" />
          <el-table-column label="进度" min-width="150">
            <template #default="{ row }">
              <el-progress :percentage="percent(row)" :stroke-width="8" :show-text="false" :color="progressColor(row)" />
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
      <template #header>
        <div class="card-title-row">
          <span>质量异常明细</span>
          <el-tag size="small" type="danger" effect="plain">{{ defects.length }} 条</el-tag>
        </div>
      </template>
      <el-table :data="defects.slice(0, 8)" size="small" stripe>
        <el-table-column prop="boardSn" label="板码" min-width="160" />
        <el-table-column prop="defectType" label="缺陷" width="80" />
        <el-table-column prop="severity" label="等级" width="70" />
        <el-table-column prop="position" label="位置" width="70" />
        <el-table-column prop="description" label="描述" min-width="260" />
        <el-table-column label="照片" width="70">
          <template #default="{ row }">
            <el-image v-if="row.photoUrl" :src="row.photoUrl" :preview-src-list="[row.photoUrl]" preview-teleported fit="cover"
                      style="width:44px;height:44px;border-radius:6px" />
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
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
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { getDashboard, subscribeUpdates } from '../api'
import PageHeader from './PageHeader.vue'
import SmtLine3D from './SmtLine3D.vue'

const loading = ref(false)
const overview = ref({})
let offUpdates = null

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

function progressColor(row) {
  const p = percent(row)
  if (p >= 80) return '#14b8a6'
  if (p >= 50) return '#3b82f6'
  return '#f59e0b'
}

function statusType(s) {
  if (s === '生产中') return 'success'
  if (s === '已排产') return 'warning'
  if (s === '已完工') return 'info'
  if (s === '首件不合格') return 'danger'
  return 'info'
}

function defectType(s) {
  if (s === '待处理') return 'danger'
  if (s === '返修中') return 'warning'
  if (s === '已返修' || s === '已关闭') return 'success'
  if (s === '已报废') return 'danger'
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

onMounted(() => {
  load()
  offUpdates = subscribeUpdates(() => load())
})

onBeforeUnmount(() => {
  if (offUpdates) offUpdates()
})
</script>

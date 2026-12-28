<template>
  <div class="page">
    <PageHeader title="工人绩效" subtitle="按人员、班次、日期汇总 · 数据来自 MES 报工、检验与返修记录" icon="◫">
      <div class="perf-tools">
        <span class="perf-tools-label">日期</span>
        <el-select v-model="selectedDate" size="small" style="width: 140px">
          <el-option label="全部日期" value="全部" />
          <el-option v-for="d in dates" :key="d" :label="d" :value="d" />
        </el-select>
      </div>
    </PageHeader>

    <div class="kpi-grid perf-kpis">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">总产量</div>
        <div class="value">{{ stats.totalOutput }}<span class="unit">pcs</span></div>
        <div class="kpi-hint">当前筛选 {{ stats.rowCount }} 条记录</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">平均 FPY</div>
        <div class="value">{{ stats.avgFpy }}<span class="unit">%</span></div>
        <div class="kpi-hint">按产量加权</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">返修总数</div>
        <div class="value">{{ stats.totalRework }}<span class="unit">次</span></div>
        <div class="kpi-hint">返修/复检记录汇总</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">总工时</div>
        <div class="value">{{ stats.totalHours }}<span class="unit">h</span></div>
        <div class="kpi-hint">考勤打卡累计</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-slate">
        <div class="label">参与员工</div>
        <div class="value">{{ stats.workerCount }}<span class="unit">人</span></div>
        <div class="kpi-hint">有产出人员</div>
      </div>
    </div>

    <div class="perf-main">
      <el-card class="perf-chart-card">
        <template #header>
          <div class="card-title-row">
            <span>人员产量与 FPY</span>
            <el-tag size="small" effect="plain" type="success">按产量排序</el-tag>
          </div>
        </template>
        <div ref="chartEl" class="chart perf-chart"></div>
      </el-card>

      <el-card class="perf-info-card">
        <template #header>
          <div class="card-title-row">
            <span>指标说明</span>
            <el-tag size="small" effect="plain" type="success">报工联动</el-tag>
          </div>
        </template>
        <div class="perf-info">
          <div class="info-item">
            <span class="info-dot dot-blue"></span>
            <div>
              <div class="info-title">产量</div>
              <div class="info-desc">按人员汇总工单报工数量（pcs）。</div>
            </div>
          </div>
          <div class="info-item">
            <span class="info-dot dot-teal"></span>
            <div>
              <div class="info-title">平均 FPY</div>
              <div class="info-desc">演示口径：按员工产出与返修量计算，再按产量加权。</div>
            </div>
          </div>
          <div class="info-item">
            <span class="info-dot dot-amber"></span>
            <div>
              <div class="info-title">返修与工时</div>
              <div class="info-desc">返修/复检完成后自动累加，工时由考勤上下班打卡自动累计。</div>
            </div>
          </div>
          <div class="shift-brief">
            <div class="shift-brief-title">班次速览</div>
            <div v-for="s in shiftStats" :key="s.shift" class="shift-row">
              <el-tag size="small" effect="plain" :type="s.shift === 'A班' ? 'success' : 'warning'">{{ s.shift }}</el-tag>
              <span>产量 <b>{{ s.output }}</b></span>
              <span>FPY <b>{{ s.fpyText }}</b></span>
              <span>返修 <b>{{ s.rework }}</b></span>
            </div>
          </div>
          <div class="info-quote">“质量追溯不只是查记录，还能反哺人员与班次管理。”</div>
          <div class="info-note">工单报工与返修/复检完成后自动更新；当前为课程演示口径。</div>
        </div>
      </el-card>
    </div>

    <el-card class="perf-table-card">
      <template #header>
        <div class="card-title-row">
          <span>绩效明细</span>
          <span class="perf-table-meta">共 {{ filteredRows.length }} 条 · 点击表头可排序</span>
        </div>
      </template>
      <el-table :data="filteredRows" size="small" stripe style="width: 100%">
        <el-table-column prop="workerNo" label="工号" width="90" />
        <el-table-column prop="workerName" label="姓名" min-width="110" />
        <el-table-column prop="workDate" label="日期" min-width="130" sortable />
        <el-table-column prop="shift" label="班次" width="90">
          <template #default="{ row }">
            <el-tag size="small" effect="plain" :type="row.shift === 'A班' ? 'success' : 'warning'" disable-transitions>{{ row.shift }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="outputQty" label="产量" width="100" sortable align="right" />
        <el-table-column prop="fpy" label="FPY" min-width="200" sortable>
          <template #default="{ row }">
            <div v-if="hasOutput(row)" class="fpy-cell">
              <span class="fpy-num" :class="fpyClass(row.fpy)">{{ row.fpy }}%</span>
              <el-progress :percentage="Number(row.fpy || 0)" :stroke-width="6" :show-text="false"
                           :color="fpyColor(row.fpy)" style="flex: 1" />
            </div>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="reworkQty" label="返修数" width="100" sortable align="right" />
        <el-table-column prop="workHours" label="工时" width="90" sortable align="right">
          <template #default="{ row }">{{ row.workHours }} h</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { getPerformance, subscribeUpdates } from '../api'
import PageHeader from './PageHeader.vue'

const rows = ref([])
const chartEl = ref(null)
const selectedDate = ref('全部')
let chart = null
let offUpdates = null

const dates = computed(() =>
  [...new Set(rows.value.map(r => r.workDate))].filter(Boolean).sort().reverse()
)

const filteredRows = computed(() =>
  selectedDate.value === '全部'
    ? rows.value
    : rows.value.filter(r => r.workDate === selectedDate.value)
)

const stats = computed(() => {
  const list = filteredRows.value
  const totalOutput = list.reduce((s, r) => s + Number(r.outputQty || 0), 0)
  const totalRework = list.reduce((s, r) => s + Number(r.reworkQty || 0), 0)
  const totalHours = list.reduce((s, r) => s + Number(r.workHours || 0), 0)
  const weightedFpy = totalOutput > 0
    ? list.reduce((s, r) => s + Number(r.outputQty || 0) * Number(r.fpy || 0), 0) / totalOutput
    : 0
  const workerCount = new Set(
    list.filter(r => Number(r.outputQty || 0) > 0).map(r => r.workerNo)
  ).size
  return {
    totalOutput: totalOutput.toLocaleString(),
    totalRework,
    totalHours,
    avgFpy: weightedFpy.toFixed(2),
    workerCount,
    rowCount: list.length
  }
})

const shiftStats = computed(() => {
  const map = new Map()
  for (const r of filteredRows.value) {
    const key = r.shift || '未知'
    if (!map.has(key)) map.set(key, { shift: key, output: 0, rework: 0, weighted: 0 })
    const s = map.get(key)
    const out = Number(r.outputQty || 0)
    s.output += out
    s.rework += Number(r.reworkQty || 0)
    s.weighted += out * Number(r.fpy || 0)
  }
  return [...map.values()]
    .sort((a, b) => b.output - a.output)
    .map(s => ({
      shift: s.shift,
      output: s.output.toLocaleString(),
      rework: s.rework,
      fpyText: s.output > 0 ? (s.weighted / s.output).toFixed(2) + '%' : '—'
    }))
})

function hasOutput(row) {
  return Number(row.outputQty || 0) > 0
}

function fpyColor(value) {
  const n = Number(value)
  if (n >= 98) return '#16a34a'
  if (n >= 95) return '#f59e0b'
  return '#ef4444'
}

function fpyClass(value) {
  const n = Number(value)
  if (n >= 98) return 'fpy-good'
  if (n >= 95) return 'fpy-warn'
  return 'fpy-bad'
}

function render() {
  if (!chartEl.value) return
  const grouped = new Map()
  for (const r of filteredRows.value) {
    const name = r.workerName || r.workerNo
    if (!grouped.has(name)) grouped.set(name, { name, output: 0, weighted: 0 })
    const g = grouped.get(name)
    const out = Number(r.outputQty || 0)
    g.output += out
    g.weighted += out * Number(r.fpy || 0)
  }
  const entries = [...grouped.values()].sort((a, b) => b.output - a.output)
  const names = entries.map(e => e.name)
  const output = entries.map(e => e.output)
  const fpy = entries.map(e => e.output > 0 ? Number((e.weighted / e.output).toFixed(2)) : null)
  const fpyValues = fpy.filter(v => v !== null)
  const fpyMin = fpyValues.length
    ? Math.max(0, Math.floor(Math.min(...fpyValues) / 5) * 5 - 5)
    : 0

  if (chart) chart.dispose()
  chart = echarts.init(chartEl.value)
  chart.setOption({
    animationDuration: 600,
    animationEasing: 'cubicOut',
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params) => {
        const i = params[0].dataIndex
        const f = fpy[i]
        return `<b>${params[0].axisValue}</b><br/>产量：${output[i]} pcs<br/>FPY：${f === null ? '—' : f + '%'}`
      }
    },
    legend: {
      top: 0, right: 4, itemWidth: 14, itemHeight: 8,
      textStyle: { color: '#64748b', fontSize: 12 }
    },
    grid: { left: 10, right: 14, top: 46, bottom: 6, containLabel: true },
    xAxis: {
      type: 'category', data: names,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisLabel: { color: '#64748b', fontSize: 12 }
    },
    yAxis: [
      {
        type: 'value', name: '产量',
        nameTextStyle: { color: '#94a3b8', padding: [0, 0, 0, -28] },
        axisLabel: { color: '#94a3b8' },
        axisLine: { show: false }, axisTick: { show: false },
        splitLine: { lineStyle: { color: '#eef2f6', type: 'dashed' } }
      },
      {
        type: 'value', name: 'FPY(%)', min: fpyMin, max: 100, position: 'right',
        nameTextStyle: { color: '#94a3b8', padding: [0, -20, 0, 0] },
        axisLabel: { color: '#94a3b8', formatter: '{value}%' },
        axisLine: { show: false }, axisTick: { show: false },
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: '产量', type: 'bar', yAxisIndex: 0, data: output, barWidth: 34,
        itemStyle: {
          borderRadius: [8, 8, 0, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#3b82f6' },
            { offset: 1, color: '#bfdbfe' }
          ])
        },
        label: { show: true, position: 'top', color: '#1d4ed8', fontWeight: 700, fontSize: 11 }
      },
      {
        name: 'FPY', type: 'line', yAxisIndex: 1, data: fpy,
        smooth: true, connectNulls: false,
        symbol: 'circle', symbolSize: 8,
        lineStyle: { width: 3, color: '#14b8a6' },
        itemStyle: { color: '#14b8a6', borderColor: '#fff', borderWidth: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(20,184,166,0.16)' },
            { offset: 1, color: 'rgba(20,184,166,0.01)' }
          ])
        },
        label: { show: false }
      }
    ]
  })
}

function onResize() {
  if (chart) chart.resize()
}

watch(selectedDate, () => nextTick(render))
watch(dates, (list) => {
  if (selectedDate.value !== '全部' && !list.includes(selectedDate.value)) {
    selectedDate.value = '全部'
  }
})

async function load() {
  const { data } = await getPerformance()
  rows.value = data
  await nextTick()
  render()
}

onMounted(async () => {
  await load()
  window.addEventListener('resize', onResize)
  offUpdates = subscribeUpdates(() => load())
})

onBeforeUnmount(() => {
  if (offUpdates) offUpdates()
  window.removeEventListener('resize', onResize)
  if (chart) chart.dispose()
})
</script>

<style scoped>
.perf-tools {
  display: flex;
  align-items: center;
  gap: 8px;
}

.perf-tools-label {
  color: rgba(255, 255, 255, 0.78);
  font-size: 12px;
}

.perf-kpis {
  animation: perf-in 0.35s ease 0.04s both;
}

.perf-main {
  display: grid;
  grid-template-columns: minmax(0, 1.8fr) minmax(280px, 1fr);
  gap: 14px;
  animation: perf-in 0.35s ease 0.08s both;
}

.perf-chart {
  height: 360px;
}

.perf-info {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.info-item {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.info-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  margin-top: 4px;
  flex: none;
}

.dot-blue { background: #3b82f6; box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.12); }
.dot-teal { background: #14b8a6; box-shadow: 0 0 0 4px rgba(20, 184, 166, 0.12); }
.dot-amber { background: #f59e0b; box-shadow: 0 0 0 4px rgba(245, 158, 11, 0.12); }

.info-title {
  font-weight: 700;
  font-size: 13px;
  color: #1e293b;
}

.info-desc {
  margin-top: 2px;
  color: #64748b;
  font-size: 12px;
  line-height: 1.6;
}

.shift-brief {
  padding-top: 12px;
  border-top: 1px dashed #e2e8f0;
}

.shift-brief-title {
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 700;
  color: #334155;
}

.shift-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 0;
  color: #64748b;
  font-size: 12px;
}

.shift-row b {
  color: #1e293b;
}

.info-quote {
  margin-top: 2px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #f0fdfa;
  border: 1px solid #ccfbf1;
  color: #0f766e;
  font-size: 12px;
  line-height: 1.6;
}

.info-note {
  color: #94a3b8;
  font-size: 11px;
  line-height: 1.6;
}

.perf-table-card {
  margin-top: 14px;
}

.perf-table-meta {
  color: #94a3b8;
  font-size: 12px;
  font-weight: 400;
}

.fpy-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.fpy-num {
  width: 54px;
  font-weight: 700;
  font-size: 12px;
}

.fpy-num.fpy-good { color: #15803d; }
.fpy-num.fpy-warn { color: #b45309; }
.fpy-num.fpy-bad { color: #dc2626; }

@keyframes perf-in {
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (max-width: 1100px) {
  .perf-main { grid-template-columns: 1fr; }
}

@media (max-width: 700px) {
  .perf-chart { height: 300px; }
}
</style>

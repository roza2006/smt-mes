<template>
  <div class="page">
    <PageHeader title="质量分析" subtitle="检验合格率 · 缺陷帕累托 · 工单 FPY · SPC 过程能力" icon="◔">
      <el-tag size="small" effect="dark" type="success" round>检验 {{ data.inspectionTotal || 0 }} 条</el-tag>
      <el-tag size="small" effect="dark" round>SPC {{ (data.spc || []).length }} 项</el-tag>
    </PageHeader>

    <div class="kpi-grid">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">检验总数</div>
        <div class="value">{{ data.inspectionTotal || 0 }}<span class="unit">条</span></div>
        <div class="kpi-hint">AOI / FCT / 首件</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">合格数</div>
        <div class="value">{{ data.inspectionPass || 0 }}<span class="unit">条</span></div>
        <div class="kpi-hint">合格记录</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-red">
        <div class="label">不合格数</div>
        <div class="value">{{ data.inspectionFail || 0 }}<span class="unit">条</span></div>
        <div class="kpi-hint">不合格记录</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">检验合格率</div>
        <div class="value">{{ data.passRate || 0 }}<span class="unit">%</span></div>
        <div class="kpi-hint">整体合格率</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">缺陷记录</div>
        <div class="value">{{ (data.defects || []).length }}<span class="unit">条</span></div>
        <div class="kpi-hint">全部缺陷</div>
      </div>
    </div>

    <div class="two-col">
      <el-card class="quality-card">
        <template #header>
          <div class="card-title-row">
            <span>缺陷帕累托</span>
            <el-tag size="small" effect="plain" type="success">Top 缺陷</el-tag>
          </div>
        </template>
        <div ref="paretoEl" class="chart"></div>
        <div class="chart-foot">
          <span>共 <b>{{ paretoTotal }}</b> 条缺陷</span>
          <span>前 3 类占 <b>{{ paretoTop3Share }}%</b></span>
        </div>
      </el-card>
      <el-card class="quality-card">
        <template #header>
          <div class="card-title-row">
            <span>工单 FPY 对比</span>
            <el-tag size="small" effect="plain">按工单</el-tag>
          </div>
        </template>
        <div ref="fpyEl" class="chart"></div>
        <div class="chart-foot">
          <span>有效工单 <b>{{ validFpyOrders.length }}</b> 个</span>
          <span>平均 FPY <b>{{ avgFpy }}%</b></span>
        </div>
      </el-card>
    </div>

    <div class="two-col" style="margin-top:14px">
      <el-card class="quality-card">
        <template #header>
          <div class="card-title-row">
            <span>检验结果构成</span>
            <el-tag size="small" effect="plain">合格 / 不合格</el-tag>
          </div>
        </template>
        <div class="ring-layout">
          <div ref="pieEl" class="chart ring-chart"></div>
          <div class="ring-side">
            <div class="ring-side-item good">
              <span class="ring-side-dot"></span>
              <div>
                <div class="ring-side-label">合格</div>
                <div class="ring-side-value">{{ data.inspectionPass || 0 }}<span>条</span></div>
              </div>
            </div>
            <div class="ring-side-item bad">
              <span class="ring-side-dot"></span>
              <div>
                <div class="ring-side-label">不合格</div>
                <div class="ring-side-value">{{ data.inspectionFail || 0 }}<span>条</span></div>
              </div>
            </div>
          </div>
        </div>
        <div class="chart-foot">
          <span>检验总记录 <b>{{ data.inspectionTotal || 0 }}</b> 条</span>
          <span>合格率 <b>{{ data.passRate || 0 }}%</b></span>
        </div>
      </el-card>
      <el-card class="quality-card">
        <template #header>
          <div class="card-title-row">
            <span>回流焊峰值温度趋势</span>
            <el-tag size="small" effect="plain" type="warning">LSL / USL</el-tag>
          </div>
        </template>
        <div ref="paramEl" class="chart"></div>
        <div class="chart-foot">
          <span>均值 <b>{{ peakStats.avg }}℃</b></span>
          <span>峰值 <b>{{ peakStats.max }}℃</b></span>
          <span>规格 <b>{{ peakStats.lsl }}–{{ peakStats.usl }}℃</b></span>
        </div>
      </el-card>
    </div>

    <el-card style="margin-top:14px">
      <template #header>
        <div class="card-title-row">
          <span>SPC 过程能力（回流焊工艺参数）</span>
          <el-tag size="small" effect="plain">Cp / Cpk</el-tag>
        </div>
      </template>
      <el-table :data="data.spc || []" size="small" border stripe>
        <el-table-column prop="paramName" label="工艺参数" min-width="150" />
        <el-table-column prop="sampleCount" label="样本数" width="80" align="center" />
        <el-table-column prop="mean" label="均值" width="90" align="center" />
        <el-table-column prop="sigma" label="标准差 σ" width="100" align="center" />
        <el-table-column prop="lsl" label="规格下限" width="90" align="center" />
        <el-table-column prop="usl" label="规格上限" width="90" align="center" />
        <el-table-column prop="cp" label="Cp" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.cp !== null && row.cp !== undefined" size="small" :type="cpType(row.cp)" effect="light">{{ row.cp }}</el-tag>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="cpk" label="Cpk" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.cpk !== null && row.cpk !== undefined" size="small" :type="cpType(row.cpk)" effect="light">{{ row.cpk }}</el-tag>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top:8px;color:#6b7280;font-size:12px">
        Cp = (USL - LSL) / (6σ)，Cpk = min((USL - μ) / (3σ), (μ - LSL) / (3σ))；标准差按样本标准差（n-1）计算。
      </div>
    </el-card>

    <el-card style="margin-top:14px">
      <template #header>
        <div class="card-title-row">
          <span>质量异常明细</span>
          <el-tag size="small" type="danger" effect="plain">{{ (data.defects || []).length }} 条</el-tag>
        </div>
      </template>
      <el-table :data="data.defects || []" size="small" border stripe>
        <el-table-column prop="boardSn" label="板码" min-width="160" />
        <el-table-column prop="defectType" label="缺陷" width="80" />
        <el-table-column prop="severity" label="等级" width="70" />
        <el-table-column prop="position" label="位置" width="70" />
        <el-table-column prop="description" label="描述" min-width="240" />
        <el-table-column label="照片" width="70">
          <template #default="{ row }">
            <el-image v-if="row.photoUrl" :src="row.photoUrl" :preview-src-list="[row.photoUrl]" preview-teleported fit="cover"
                      style="width:44px;height:44px;border-radius:6px">
              <template #toolbar="toolbar">
                <el-button link size="small" style="color:#fff;margin:0 6px" @click.stop="choosePhoto(row)">换图</el-button>
                <el-button link size="small" style="color:#ff9c9c;margin:0 6px" @click.stop="removePhoto(row)">删图</el-button>
                <i class="el-image-viewer__actions__divider"></i>
                <el-icon @click.stop="toolbar.actions('zoomOut')"><ZoomOut /></el-icon>
                <el-icon @click.stop="toolbar.actions('zoomIn')"><ZoomIn /></el-icon>
                <i class="el-image-viewer__actions__divider"></i>
                <el-icon @click.stop="toolbar.actions('anticlockwise')"><RefreshLeft /></el-icon>
                <el-icon @click.stop="toolbar.actions('clockwise')"><RefreshRight /></el-icon>
              </template>
            </el-image>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="defectStatusType(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reporter" label="上报人" width="90" />
        <el-table-column prop="reportTime" label="上报时间" width="160" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="choosePhoto(row)">{{ row.photoUrl ? '换图' : '补图' }}</el-button>
            <el-button v-if="row.photoUrl" link type="danger" @click="removePhoto(row)">删图</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    <input ref="photoInput" type="file" accept="image/*" style="display:none" @change="onPhotoSelected" />
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage, ElMessageBox } from 'element-plus'
import { RefreshLeft, RefreshRight, ZoomIn, ZoomOut } from '@element-plus/icons-vue'
import api, { getQuality, subscribeUpdates } from '../api'
import PageHeader from './PageHeader.vue'

const data = ref({})
const photoInput = ref(null)
const photoTargetId = ref(null)
let offUpdates = null
const paretoEl = ref(null)
const fpyEl = ref(null)
const pieEl = ref(null)
const paramEl = ref(null)
let charts = []

const paretoTotal = computed(() =>
  (data.value.defectPareto || []).reduce((sum, item) => sum + Number(item.value || 0), 0)
)

const paretoTop3Share = computed(() => {
  const list = [...(data.value.defectPareto || [])]
  const total = list.reduce((sum, item) => sum + Number(item.value || 0), 0)
  if (!total) return '0.0'
  const top = list
    .sort((a, b) => Number(b.value || 0) - Number(a.value || 0))
    .slice(0, 3)
    .reduce((sum, item) => sum + Number(item.value || 0), 0)
  return ((top / total) * 100).toFixed(1)
})

const validFpyOrders = computed(() =>
  (data.value.fpyByOrder || []).filter((item) => Number(item.fpy || 0) > 0)
)

const avgFpy = computed(() => {
  const list = validFpyOrders.value
  if (!list.length) return '—'
  return (list.reduce((sum, item) => sum + Number(item.fpy || 0), 0) / list.length).toFixed(2)
})

const peakStats = computed(() => {
  const rows = (data.value.qualityParams || []).filter((item) => item.paramName === '峰值温度')
  const values = rows.map((item) => Number(item.paramValue || 0))
  return {
    lsl: rows.length ? Number(rows[0].standardMin) : 240,
    usl: rows.length ? Number(rows[0].standardMax) : 250,
    avg: values.length ? (values.reduce((sum, value) => sum + value, 0) / values.length).toFixed(1) : '-',
    max: values.length ? Math.max(...values).toFixed(1) : '-'
  }
})

const tooltipBase = {
  backgroundColor: 'rgba(15, 23, 42, 0.94)',
  borderWidth: 0,
  padding: [12, 14],
  textStyle: { color: '#e2e8f0', fontSize: 12 },
  extraCssText: 'border-radius:12px;box-shadow:0 18px 40px rgba(15,23,42,.22);'
}

function initChart(el, option) {
  if (!el) return null
  const chart = echarts.init(el)
  chart.setOption(option)
  charts.push(chart)
  return chart
}

function cpType(value) {
  const n = Number(value)
  if (n >= 1.33) return 'success'
  if (n >= 1) return 'warning'
  return 'danger'
}

function defectStatusType(s) {
  if (s === '待处理') return 'danger'
  if (s === '返修中') return 'warning'
  if (s === '已返修' || s === '已关闭') return 'success'
  if (s === '已报废') return 'danger'
  return 'info'
}

function choosePhoto(row) {
  photoTargetId.value = row.id
  if (photoInput.value) {
    photoInput.value.value = ''
    photoInput.value.click()
  }
}

async function onPhotoSelected(event) {
  const file = event.target.files && event.target.files[0]
  if (!file) return
  try {
    const form = new FormData()
    form.append('file', file)
    const { data: upload } = await api.post('/files/upload', form)
    if (!upload.success) {
      ElMessage.error(upload.message || '照片上传失败')
      return
    }
    const { data } = await api.put(`/quality/defects/${photoTargetId.value}/photo`, { photoUrl: upload.url })
    if (!data.success) {
      ElMessage.error(data.message || '照片更新失败')
      return
    }
    ElMessage.success(data.message || '缺陷照片已更新')
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || e.message || '照片更新失败')
  }
}

async function removePhoto(row) {
  try {
    await ElMessageBox.confirm('确定删除这条缺陷的照片吗？', '删除照片', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    const { data } = await api.put(`/quality/defects/${row.id}/photo`, { photoUrl: '' })
    if (!data.success) {
      ElMessage.error(data.message || '删除失败')
      return
    }
    ElMessage.success(data.message || '缺陷照片已删除')
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '删除失败')
  }
}

function renderCharts() {
  charts.forEach(c => c.dispose())
  charts = []

  const pareto = data.value.defectPareto || []
  const paretoValues = pareto.map(x => Number(x.value || 0))
  const total = paretoValues.reduce((sum, value) => sum + value, 0) || 1
  let running = 0
  const cumulative = paretoValues.map((value) => {
    running += value
    return Number(((running / total) * 100).toFixed(1))
  })
  initChart(paretoEl.value, {
    animationDuration: 800,
    animationEasing: 'cubicOut',
    tooltip: {
      ...tooltipBase,
      trigger: 'axis',
      confine: true,
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(20, 184, 166, 0.06)' } },
      formatter: (params) => {
        const index = params?.[0]?.dataIndex ?? 0
        const item = pareto[index] || {}
        return `<div style="font-weight:700;margin-bottom:6px">${item.name || ''}</div>
          <div>缺陷数量：<b style="color:#5eead4">${item.value || 0}</b> 条</div>
          <div>累计占比：<b style="color:#fbbf24">${cumulative[index] ?? 0}%</b></div>`
      }
    },
    legend: {
      top: 0, left: 'center', icon: 'roundRect', itemWidth: 10, itemHeight: 10, itemGap: 20,
      textStyle: { color: '#64748b', fontSize: 11 }
    },
    grid: { left: 12, right: 16, top: 50, bottom: 10, containLabel: true },
    xAxis: {
      type: 'category', data: pareto.map(x => x.name),
      axisTick: { show: false }, axisLine: { show: false },
      axisLabel: { color: '#64748b', interval: 0, fontSize: 12, margin: 12 }
    },
    yAxis: [
      {
        type: 'value', name: '数量', minInterval: 1,
        nameTextStyle: { color: '#94a3b8', fontSize: 11, padding: [0, 0, 6, 0] },
        axisLabel: { color: '#94a3b8' },
        axisLine: { show: false }, axisTick: { show: false },
        splitLine: { lineStyle: { color: '#eef2f6', type: 'dashed' } }
      },
      {
        type: 'value', name: '累计%', min: 0, max: 100,
        nameTextStyle: { color: '#94a3b8', fontSize: 11, padding: [0, 6, 6, 0] },
        axisLabel: { color: '#94a3b8', formatter: '{value}%' },
        axisLine: { show: false }, axisTick: { show: false }, splitLine: { show: false }
      }
    ],
    series: [
      {
        name: '数量', type: 'bar', data: paretoValues, barMaxWidth: 36,
        itemStyle: {
          borderRadius: [12, 12, 2, 2],
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#0f766e' },
            { offset: 0.55, color: '#14b8a6' },
            { offset: 1, color: '#a7f3d0' }
          ]),
          shadowBlur: 14, shadowColor: 'rgba(15, 118, 110, 0.22)', shadowOffsetY: 6
        },
        label: { show: true, position: 'top', color: '#0f766e', fontSize: 12, fontWeight: 800, distance: 8 },
        emphasis: { itemStyle: { shadowBlur: 22, shadowColor: 'rgba(15, 118, 110, 0.32)' } }
      },
      {
        name: '累计', type: 'line', yAxisIndex: 1, data: cumulative,
        smooth: 0.4, symbol: 'circle', symbolSize: 8,
        lineStyle: {
          width: 3,
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#f59e0b' },
            { offset: 1, color: '#fbbf24' }
          ]),
          shadowBlur: 10, shadowColor: 'rgba(245, 158, 11, 0.25)'
        },
        itemStyle: {
          color: '#f59e0b', borderColor: '#ffffff', borderWidth: 2,
          shadowBlur: 6, shadowColor: 'rgba(245, 158, 11, 0.45)'
        },
        markLine: {
          symbol: 'none', silent: true,
          lineStyle: { type: 'dashed', color: '#cbd5e1', width: 1.2 },
          label: { show: true, position: 'insideEndTop', formatter: '80%', color: '#94a3b8', fontSize: 10 },
          data: [{ yAxis: 80 }]
        }
      }
    ]
  })

  const fpyRows = [...(data.value.fpyByOrder || [])]
    .sort((a, b) => Number(b.fpy || 0) - Number(a.fpy || 0))
  const fpyValues = fpyRows.map(x => Number(x.fpy || 0))
  const positiveFpy = fpyValues.filter(value => value > 0)
  const fpyAvg = positiveFpy.length
    ? positiveFpy.reduce((sum, value) => sum + value, 0) / positiveFpy.length
    : 0
  initChart(fpyEl.value, {
    animationDuration: 800,
    animationEasing: 'cubicOut',
    tooltip: {
      ...tooltipBase,
      trigger: 'axis',
      confine: true,
      axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(59, 130, 246, 0.06)' } },
      formatter: (params) => {
        const index = params?.[0]?.dataIndex ?? 0
        const row = fpyRows[index] || {}
        return `<div style="font-weight:700;margin-bottom:6px">${row.orderNo || ''}</div>
          <div>工单 FPY：<b style="color:#60a5fa">${Number(row.fpy || 0)}%</b></div>`
      }
    },
    grid: { left: 8, right: 54, top: 18, bottom: 10, containLabel: true },
    xAxis: {
      type: 'value', min: 0, max: 100,
      axisLabel: { color: '#94a3b8', formatter: '{value}%' },
      axisLine: { show: false }, axisTick: { show: false },
      splitLine: { lineStyle: { color: '#eef2f6', type: 'dashed' } }
    },
    yAxis: {
      type: 'category', inverse: true, data: fpyRows.map(x => x.orderNo),
      axisLine: { show: false }, axisTick: { show: false },
      axisLabel: { color: '#334155', fontSize: 11, fontWeight: 600, margin: 14 }
    },
    series: [{
      type: 'bar', data: fpyValues, barWidth: 18, showBackground: true,
      backgroundStyle: { color: '#f1f5f9', borderRadius: 9 },
      itemStyle: {
        borderRadius: 9,
        color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
          { offset: 0, color: '#1d4ed8' },
          { offset: 1, color: '#60a5fa' }
        ])
      },
      label: {
        show: true, position: 'right',
        formatter: (p) => {
          const value = Number(p.value || 0)
          return value > 0 ? `${Number(value.toFixed(2))}%` : '—'
        },
        color: '#1d4ed8', fontSize: 12, fontWeight: 800
      },
      markLine: fpyAvg > 0 ? {
        symbol: 'none', silent: true,
        lineStyle: { type: 'dashed', color: '#f59e0b', width: 1.2 },
        label: { show: false },
        data: [{ xAxis: Number(fpyAvg.toFixed(2)) }]
      } : undefined,
      emphasis: { itemStyle: { shadowBlur: 14, shadowColor: 'rgba(29, 78, 216, 0.25)' } }
    }]
  })

  initChart(pieEl.value, {
    animationDuration: 900,
    tooltip: {
      ...tooltipBase,
      trigger: 'item',
      confine: true,
      formatter: () => `<div style="font-weight:700;margin-bottom:6px">检验合格率</div>
        <div>合格 <b style="color:#2dd4bf">${data.value.inspectionPass || 0}</b> 条 · 不合格 <b style="color:#fb7185">${data.value.inspectionFail || 0}</b> 条</div>`
    },
    series: [{
      type: 'gauge',
      startAngle: 210, endAngle: -30, min: 0, max: 100,
      radius: '88%', center: ['50%', '57%'],
      progress: {
        show: true, width: 18, roundCap: true,
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 1, 1, [
            { offset: 0, color: '#0f766e' },
            { offset: 1, color: '#5eead4' }
          ]),
          shadowBlur: 18, shadowColor: 'rgba(20, 184, 166, 0.28)'
        }
      },
      axisLine: { lineStyle: { width: 18, color: [[1, '#eef2f6']] } },
      pointer: { show: false },
      axisTick: { show: false },
      splitLine: { show: false },
      axisLabel: { show: false },
      anchor: { show: false },
      title: {
        show: true, offsetCenter: [0, '36%'],
        color: '#94a3b8', fontSize: 12
      },
      detail: {
        valueAnimation: true, offsetCenter: [0, '0%'],
        formatter: (value) => `${Math.round(Number(value || 0))}%`,
        color: '#0f766e', fontSize: 32, fontWeight: 800
      },
      data: [{ value: Number(data.value.passRate || 0), name: '检验合格率' }]
    }]
  })

  const allPeak = (data.value.qualityParams || []).filter(p => p.paramName === '峰值温度')
  const lsl = peakStats.value.lsl
  const usl = peakStats.value.usl
  const params = allPeak.slice(0, 20).reverse()
  const temperatures = params.map(p => Number(p.paramValue || 0))
  initChart(paramEl.value, {
    animationDuration: 800,
    animationEasing: 'cubicOut',
    tooltip: {
      ...tooltipBase,
      trigger: 'axis',
      confine: true,
      formatter: (params) => {
        const point = params?.[0] || {}
        const value = Number(point.value || 0)
        const inSpec = value >= lsl && value <= usl
        return `<div style="font-weight:700;margin-bottom:6px">${point.axisValue || ''}</div>
          <div>峰值温度：<b style="color:#fbbf24">${value}℃</b></div>
          <div>${inSpec ? '规格内' : '超出规格'}</div>`
      }
    },
    grid: { left: 12, right: 16, top: 28, bottom: 8, containLabel: true },
    xAxis: {
      type: 'category', boundaryGap: false,
      data: params.map(p => (p.recordTime || '').slice(11, 16)),
      axisTick: { show: false }, axisLine: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 10, margin: 10 }
    },
    yAxis: {
      type: 'value', name: '℃', min: 235, max: 255,
      nameTextStyle: { color: '#94a3b8', fontSize: 11 },
      axisLabel: { color: '#94a3b8' },
      axisLine: { show: false }, axisTick: { show: false },
      splitLine: { lineStyle: { color: '#eef2f6', type: 'dashed' } }
    },
    series: [{
      type: 'line', data: temperatures, smooth: 0.25,
      showSymbol: false, symbol: 'circle', symbolSize: 8,
      lineStyle: {
        width: 3.5,
        color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
          { offset: 0, color: '#f59e0b' },
          { offset: 1, color: '#f97316' }
        ]),
        shadowBlur: 12, shadowColor: 'rgba(245, 158, 11, 0.28)'
      },
      itemStyle: { color: '#f59e0b', borderColor: '#ffffff', borderWidth: 2 },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(245, 158, 11, 0.26)' },
          { offset: 0.7, color: 'rgba(245, 158, 11, 0.06)' },
          { offset: 1, color: 'rgba(245, 158, 11, 0.01)' }
        ])
      },
      markArea: {
        silent: true,
        itemStyle: { color: 'rgba(20, 184, 166, 0.035)' },
        data: [[{ yAxis: lsl }, { yAxis: usl }]]
      },
      markLine: {
        symbol: 'none', silent: true,
        lineStyle: { type: 'dashed', color: '#ef4444', width: 1.2 },
        label: {
          position: 'insideEndTop', formatter: '{b} {c}℃',
          fontSize: 10, fontWeight: 600, color: '#b91c1c'
        },
        data: [{ yAxis: lsl, name: 'LSL' }, { yAxis: usl, name: 'USL' }]
      }
    }]
  })
}

async function load() {
  const { data: d } = await getQuality()
  data.value = d
  await nextTick()
  renderCharts()
}

function onResize() {
  charts.forEach(c => c.resize())
}

onMounted(() => {
  load()
  window.addEventListener('resize', onResize)
  offUpdates = subscribeUpdates(() => load())
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  if (offUpdates) offUpdates()
  charts.forEach(c => c.dispose())
})
</script>

<style scoped>
.chart {
  height: 300px;
}

.quality-card {
  background: linear-gradient(180deg, #ffffff 0%, #fbfdff 100%);
}

.quality-card :deep(.el-card__header) {
  background: linear-gradient(180deg, rgba(240, 253, 250, 0.55), rgba(255, 255, 255, 0));
}

.chart-foot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 18px;
  margin-top: 2px;
  padding-top: 10px;
  border-top: 1px dashed #eef2f6;
  color: #94a3b8;
  font-size: 12px;
}

.chart-foot b {
  color: #334155;
  font-weight: 700;
}

.ring-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 150px;
  align-items: center;
  gap: 4px;
}

.ring-chart {
  background: radial-gradient(circle at 50% 57%, rgba(20, 184, 166, 0.08), transparent 62%);
  border-radius: 16px;
}

.ring-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-right: 6px;
}

.ring-side-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px;
  border-radius: 12px;
  background: #f8fafc;
  border: 1px solid #eef2f6;
  border-left: 3px solid #14b8a6;
}

.ring-side-item.bad {
  border-left-color: #ef4444;
}

.ring-side-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #14b8a6;
  box-shadow: 0 0 0 4px rgba(20, 184, 166, 0.12);
  flex: none;
}

.ring-side-item.bad .ring-side-dot {
  background: #ef4444;
  box-shadow: 0 0 0 4px rgba(239, 68, 68, 0.12);
}

.ring-side-label {
  color: #64748b;
  font-size: 11px;
}

.ring-side-value {
  color: #0f172a;
  font-size: 22px;
  font-weight: 800;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
}

.ring-side-value span {
  margin-left: 3px;
  color: #94a3b8;
  font-size: 11px;
  font-weight: 500;
}

@media (max-width: 1100px) {
  .ring-layout {
    grid-template-columns: 1fr;
  }

  .ring-side {
    flex-direction: row;
    padding-right: 0;
  }

  .ring-side-item {
    flex: 1;
  }
}
</style>

<template>
  <div class="page">
    <h2 class="page-title">质量分析</h2>
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="label">检验总数</div>
        <div class="value">{{ data.inspectionTotal || 0 }}<span class="unit">条</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">合格数</div>
        <div class="value">{{ data.inspectionPass || 0 }}<span class="unit">条</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">不合格数</div>
        <div class="value">{{ data.inspectionFail || 0 }}<span class="unit">条</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">检验合格率</div>
        <div class="value">{{ data.passRate || 0 }}<span class="unit">%</span></div>
      </div>
      <div class="kpi-card">
        <div class="label">缺陷记录</div>
        <div class="value">{{ (data.defects || []).length }}<span class="unit">条</span></div>
      </div>
    </div>

    <div class="two-col">
      <el-card>
        <template #header>缺陷帕累托</template>
        <div ref="paretoEl" class="chart"></div>
      </el-card>
      <el-card>
        <template #header>工单 FPY 对比</template>
        <div ref="fpyEl" class="chart"></div>
      </el-card>
    </div>

    <div class="two-col" style="margin-top:14px">
      <el-card>
        <template #header>检验结果构成</template>
        <div ref="pieEl" class="chart"></div>
      </el-card>
      <el-card>
        <template #header>回流焊峰值温度趋势</template>
        <div ref="paramEl" class="chart"></div>
      </el-card>
    </div>

    <el-card style="margin-top:14px">
      <template #header>质量异常明细</template>
      <el-table :data="data.defects || []" size="small" border>
        <el-table-column prop="boardSn" label="板码" min-width="160" />
        <el-table-column prop="defectType" label="缺陷" width="80" />
        <el-table-column prop="severity" label="等级" width="70" />
        <el-table-column prop="position" label="位置" width="70" />
        <el-table-column prop="description" label="描述" min-width="240" />
        <el-table-column prop="status" label="状态" width="90" />
        <el-table-column prop="reporter" label="上报人" width="90" />
        <el-table-column prop="reportTime" label="上报时间" width="160" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { getQuality } from '../api'

const data = ref({})
const paretoEl = ref(null)
const fpyEl = ref(null)
const pieEl = ref(null)
const paramEl = ref(null)
let charts = []

function initChart(el, option) {
  if (!el) return null
  const chart = echarts.init(el)
  chart.setOption(option)
  charts.push(chart)
  return chart
}

function renderCharts() {
  charts.forEach(c => c.dispose())
  charts = []
  const pareto = data.value.defectPareto || []
  initChart(paretoEl.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 40, right: 20, top: 20, bottom: 40 },
    xAxis: { type: 'category', data: pareto.map(x => x.name), axisLabel: { interval: 0 } },
    yAxis: { type: 'value', name: '数量', minInterval: 1 },
    series: [{ type: 'bar', data: pareto.map(x => x.value), barMaxWidth: 36, itemStyle: { color: '#14b8a6', borderRadius: [4, 4, 0, 0] } }]
  })

  const fpy = data.value.fpyByOrder || []
  initChart(fpyEl.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 45, right: 20, top: 20, bottom: 55 },
    xAxis: { type: 'category', data: fpy.map(x => x.orderNo), axisLabel: { rotate: 20, fontSize: 10 } },
    yAxis: { type: 'value', name: 'FPY(%)', min: 0, max: 100 },
    series: [{ type: 'bar', data: fpy.map(x => x.fpy), barMaxWidth: 36, itemStyle: { color: '#3b82f6', borderRadius: [4, 4, 0, 0] }, label: { show: true, position: 'top', formatter: '{c}%' } }]
  })

  initChart(pieEl.value, {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['42%', '66%'],
      center: ['50%', '46%'],
      data: [
        { name: '合格', value: data.value.inspectionPass || 0, itemStyle: { color: '#22c55e' } },
        { name: '不合格', value: data.value.inspectionFail || 0, itemStyle: { color: '#ef4444' } }
      ],
      label: { formatter: '{b}\n{c}' }
    }]
  })

  const params = (data.value.qualityParams || []).filter(p => p.paramName === '峰值温度').slice(0, 20).reverse()
  initChart(paramEl.value, {
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 20, bottom: 45 },
    xAxis: { type: 'category', data: params.map(p => (p.recordTime || '').slice(11, 16)), axisLabel: { fontSize: 10 } },
    yAxis: { type: 'value', name: '℃', min: 235, max: 255 },
    series: [{ type: 'line', smooth: true, data: params.map(p => p.paramValue), symbolSize: 5, lineStyle: { color: '#f59e0b' }, itemStyle: { color: '#f59e0b' }, areaStyle: { color: 'rgba(245,158,11,0.12)' } }]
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
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  charts.forEach(c => c.dispose())
})
</script>

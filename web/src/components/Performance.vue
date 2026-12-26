<template>
  <div class="page">
    <h2 class="page-title">工人绩效</h2>
    <div class="two-col">
      <el-card>
        <template #header>人员产量与 FPY</template>
        <div ref="chartEl" class="chart"></div>
      </el-card>
      <el-card>
        <template #header>绩效说明</template>
        <div style="line-height:1.9;color:#374151;font-size:13px">
          <p>绩效数据来自 MES 工单报工、检验记录和返修记录，按人员、班次、日期汇总。</p>
          <p><b>指标：</b>产量、一次通过率 FPY、返修数量、工时。</p>
          <p><b>用途：</b>线长查看班组产出；质量工程师定位高返修人员/班次；答辩时说明“质量追溯不仅是查记录，还反哺人员管理”。</p>
          <p class="muted">当前为演示数据，实际项目中由工序报工和检验记录自动汇总。</p>
        </div>
      </el-card>
    </div>

    <el-card style="margin-top:14px">
      <template #header>绩效明细</template>
      <el-table :data="rows" size="small" border>
        <el-table-column prop="workerNo" label="工号" width="80" />
        <el-table-column prop="workerName" label="姓名" width="90" />
        <el-table-column prop="workDate" label="日期" width="110" />
        <el-table-column prop="shift" label="班次" width="70" />
        <el-table-column prop="outputQty" label="产量" width="80" />
        <el-table-column prop="fpy" label="FPY(%)" width="90" />
        <el-table-column prop="reworkQty" label="返修数" width="80" />
        <el-table-column prop="workHours" label="工时" width="70" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { getPerformance } from '../api'

const rows = ref([])
const chartEl = ref(null)
let chart

function render() {
  const names = [...new Set(rows.value.map(r => r.workerName))]
  const output = names.map(n => rows.value.filter(r => r.workerName === n).reduce((s, r) => s + Number(r.outputQty || 0), 0))
  const fpy = names.map(n => {
    const list = rows.value.filter(r => r.workerName === n && Number(r.fpy) > 0)
    return list.length ? Number((list.reduce((s, r) => s + Number(r.fpy), 0) / list.length).toFixed(2)) : 0
  })
  if (chart) chart.dispose()
  chart = echarts.init(chartEl.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { top: 0 },
    grid: { left: 50, right: 50, top: 40, bottom: 35 },
    xAxis: { type: 'category', data: names },
    yAxis: [
      { type: 'value', name: '产量' },
      { type: 'value', name: 'FPY(%)', min: 0, max: 100 }
    ],
    series: [
      { name: '产量', type: 'bar', data: output, barMaxWidth: 32, itemStyle: { color: '#3b82f6', borderRadius: [4, 4, 0, 0] } },
      { name: 'FPY', type: 'line', yAxisIndex: 1, data: fpy, smooth: true, lineStyle: { color: '#14b8a6' }, itemStyle: { color: '#14b8a6' } }
    ]
  })
}

function onResize() {
  if (chart) chart.resize()
}

onMounted(async () => {
  const { data } = await getPerformance()
  rows.value = data
  await nextTick()
  render()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  if (chart) chart.dispose()
})
</script>

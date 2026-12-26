<template>
  <div class="page">
    <h2 class="page-title">工单执行</h2>
    <el-card>
      <el-table :data="orders" size="small" @row-click="open" style="cursor:pointer">
        <el-table-column prop="orderNo" label="工单号" min-width="170" />
        <el-table-column prop="productName" label="产品" min-width="180" />
        <el-table-column label="计划/完成" width="120">
          <template #default="{ row }">{{ row.planQty }} / {{ row.doneQty }}</template>
        </el-table-column>
        <el-table-column label="进度" min-width="150">
          <template #default="{ row }">
            <el-progress :percentage="percent(row)" :stroke-width="8" :show-text="false" />
          </template>
        </el-table-column>
        <el-table-column prop="currentStep" label="当前工序" width="110" />
        <el-table-column prop="fpy" label="FPY(%)" width="90" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lineName" label="产线" width="80" />
      </el-table>
    </el-card>

    <el-drawer v-model="drawer" size="46%" :title="detail.order?.orderNo || '工单详情'">
      <template v-if="detail.order">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="产品">{{ detail.order.productName }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="statusType(detail.order.status)">{{ detail.order.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="计划数量">{{ detail.order.planQty }}</el-descriptions-item>
          <el-descriptions-item label="完成数量">{{ detail.order.doneQty }}</el-descriptions-item>
          <el-descriptions-item label="当前工序">{{ detail.order.currentStep }}</el-descriptions-item>
          <el-descriptions-item label="FPY">{{ detail.order.fpy }}%</el-descriptions-item>
          <el-descriptions-item label="计划开始">{{ detail.order.plannedStart || '-' }}</el-descriptions-item>
          <el-descriptions-item label="计划结束">{{ detail.order.plannedEnd || '-' }}</el-descriptions-item>
        </el-descriptions>

        <h4 style="margin:18px 0 10px">工艺路线 / 工序进度</h4>
        <el-timeline>
          <el-timeline-item
            v-for="s in detail.steps"
            :key="s.id"
            :timestamp="s.status"
            :type="s.status === 'DONE' ? 'success' : s.status === 'RUNNING' ? 'primary' : 'info'"
          >
            <div style="font-weight:700">{{ s.stepName }} <span class="muted">{{ s.stepCode }}</span></div>
            <div class="muted">设备：{{ s.equipmentCode }} · 进度：{{ s.progress }}%</div>
            <el-progress :percentage="Number(s.progress || 0)" :stroke-width="6" :show-text="false" style="margin-top:6px" />
          </el-timeline-item>
        </el-timeline>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getWorkOrder, getWorkOrders } from '../api'

const orders = ref([])
const drawer = ref(false)
const detail = ref({ order: null, steps: [] })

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

async function open(row) {
  drawer.value = true
  const { data } = await getWorkOrder(row.id)
  detail.value = data
}

async function load() {
  const { data } = await getWorkOrders()
  orders.value = data
}

onMounted(load)
</script>

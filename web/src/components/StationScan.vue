<template>
  <div class="page">
    <PageHeader title="过站监控" subtitle="工位过站由小程序完成 · 本页负责 WIP 监控与异常手动过站" icon="⌁">
      <el-tag size="small" effect="dark" round :type="currentOrder?.status === '生产中' ? 'success' : 'info'">
        {{ currentOrder?.status || '未选择工单' }}
      </el-tag>
    </PageHeader>

    <div class="kpi-grid">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">计划 / 完成</div>
        <div class="value">{{ currentOrder?.doneQty || 0 }}<span class="unit">/ {{ currentOrder?.planQty || 0 }} pcs</span></div>
        <div class="kpi-hint">完成数来自最终工序过站板数</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">已建板码</div>
        <div class="value">{{ wip.totalBoards || 0 }}<span class="unit">块</span></div>
        <div class="kpi-hint">扫码模式按计划自动生成</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">当前工序</div>
        <div class="value station-step">{{ currentOrder?.currentStep || '—' }}</div>
        <div class="kpi-hint">扫码后自动推进</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">当前工序已过站</div>
        <div class="value">{{ currentStepPassed }}<span class="unit">块</span></div>
        <div class="kpi-hint">WIP 按单板计数</div>
      </div>
    </div>

    <el-alert
      v-if="!scanOrders.length"
      type="info"
      :closable="false"
      show-icon
      title="还没有单板扫码工单"
      description="请到“工单执行”新建工单，并勾选“单板扫码模式”；系统会按计划数量自动生成板码。"
    />

    <el-card v-else>
      <template #header>
        <div class="card-title-row">
          <span>手动过站（异常处理）</span>
          <span class="muted">正常生产由工人在小程序“扫码过站”完成；本处仅用于管理员/质检异常处理</span>
        </div>
      </template>
      <div class="station-form">
        <el-form label-width="72px" class="station-form-inner">
          <el-form-item label="工单">
            <el-select v-model="selectedOrderId" filterable placeholder="选择扫码工单" style="width: 100%" @change="onOrderChange">
              <el-option
                v-for="o in scanOrders"
                :key="o.id"
                :label="o.orderNo + ' · ' + o.productName + ' · ' + o.status"
                :value="o.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="工序">
            <el-select v-model="stepCode" placeholder="选择当前过站工序" style="width: 100%">
              <el-option v-for="s in wip.steps" :key="s.stepCode" :label="s.stepName + ' · 已过站 ' + s.passed + ' 块'" :value="s.stepCode" />
            </el-select>
          </el-form-item>
          <el-form-item label="板码">
            <el-input
              v-model="boardSn"
              placeholder="手动输入板码，如 SN-20261228-0001"
              clearable
              @keyup.enter="scan"
              @input="boardSn = boardSn.toUpperCase()"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="scanning" :disabled="!canScan" @click="scan">确认手动过站</el-button>
            <span class="muted" style="margin-left: 10px">当前工单状态：{{ currentOrder?.status || '-' }}</span>
          </el-form-item>
        </el-form>
      </div>

      <el-alert
        v-if="currentOrder && currentOrder.status !== '生产中'"
        type="warning"
        :closable="false"
        show-icon
        :title="currentOrder.status === '已排产' ? '请先完成首件检验' : '当前工单不能手动过站'"
        :description="currentOrder.status === '已排产' ? '首件合格后工单进入生产中，再扫描板码过站。' : '已暂停、首件不合格或已完工的工单不能继续过站。'"
        style="margin-top: 4px"
      />

      <el-table :data="wip.steps" size="small" border stripe class="station-table">
        <el-table-column prop="stepCode" label="工序代码" width="90" />
        <el-table-column prop="stepName" label="工序" min-width="120" />
        <el-table-column prop="equipmentCode" label="设备" width="140" />
        <el-table-column label="已过站" width="100" align="right">
          <template #default="{ row }">{{ row.passed }} / {{ row.boardTotal }} 块</template>
        </el-table-column>
        <el-table-column label="进度" min-width="160">
          <template #default="{ row }">
            <el-progress :percentage="Number(row.progress || 0)" :stroke-width="7" :show-text="false" />
            <span class="station-progress-text">{{ row.progress || 0 }}%</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'DONE' ? 'success' : row.status === 'RUNNING' ? 'primary' : 'info'" effect="light">
              {{ row.status === 'DONE' ? '已完成' : row.status === 'RUNNING' ? '进行中' : '待执行' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card v-if="wip.recentEvents && wip.recentEvents.length" class="station-card">
      <template #header>
        <div class="card-title-row">
          <span>最近过站记录</span>
          <span class="muted">最近 50 条工序事件 · 数据来自单板追溯</span>
        </div>
      </template>
      <el-table :data="wip.recentEvents" size="small" border stripe>
        <el-table-column prop="boardSn" label="板码" min-width="170" />
        <el-table-column prop="eventName" label="工序" width="110" />
        <el-table-column prop="operator" label="操作员" width="100" />
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ formatTime(row.eventTime) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api, { getWorkOrders, subscribeUpdates } from '../api'
import PageHeader from './PageHeader.vue'

const orders = ref([])
const selectedOrderId = ref(null)
const stepCode = ref('')
const boardSn = ref('')
const scanning = ref(false)
const wip = ref({ order: null, totalBoards: 0, steps: [], recentEvents: [] })
let offUpdates = null

const scanOrders = computed(() => orders.value.filter(o => o.productionMode === 'SCAN'))
const currentOrder = computed(() => wip.value.order || scanOrders.value.find(o => o.id === selectedOrderId.value) || null)
const currentStepPassed = computed(() => wip.value.steps.find(s => s.stepCode === stepCode.value)?.passed || 0)
const canScan = computed(() => Boolean(
  currentOrder.value &&
  currentOrder.value.status === '生产中' &&
  selectedOrderId.value &&
  stepCode.value &&
  boardSn.value.trim()
))

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

async function loadWip() {
  if (!selectedOrderId.value) {
    wip.value = { order: null, totalBoards: 0, steps: [], recentEvents: [] }
    return
  }
  const { data } = await api.get('/station/wip', { params: { workOrderId: selectedOrderId.value } })
  if (data.success) {
    wip.value = data
    if (!stepCode.value || !data.steps.some(s => s.stepCode === stepCode.value)) {
      const current = data.steps.find(s => s.stepName === data.order?.currentStep)
      stepCode.value = current?.stepCode
        || (data.order?.status === '已完工' ? data.steps[data.steps.length - 1]?.stepCode : null)
        || data.steps[0]?.stepCode
        || ''
    }
  }
}

async function loadOrders() {
  const { data } = await getWorkOrders()
  orders.value = data || []
  if (!selectedOrderId.value || !orders.value.some(o => o.id === selectedOrderId.value && o.productionMode === 'SCAN')) {
    const fromQuery = Number(new URLSearchParams(window.location.search).get('orderId'))
    const queryOrder = scanOrders.value.find(o => o.id === fromQuery)
    selectedOrderId.value = queryOrder?.id
      || scanOrders.value.find(o => o.status === '生产中')?.id
      || scanOrders.value[0]?.id
      || null
  }
  await loadWip()
}

async function onOrderChange() {
  stepCode.value = ''
  await loadWip()
}

async function scan() {
  if (!canScan.value) {
    if (!boardSn.value.trim()) {
      ElMessage.warning('请先扫描或输入板码')
    } else if (!selectedOrderId.value || !stepCode.value) {
      ElMessage.warning('请先选择工单和工序')
    } else {
      ElMessage.warning('当前工单不能手动过站')
    }
    return
  }
  scanning.value = true
  try {
    const { data } = await api.post('/station/scan', {
      workOrderId: selectedOrderId.value,
      boardSn: boardSn.value.trim(),
      stepCode: stepCode.value
    })
    if (!data.success) {
      ElMessage.error(data.message || '过站失败')
      return
    }
    ElMessage.success(data.message || '过站成功')
    boardSn.value = ''
    await loadOrders()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '过站失败')
  } finally {
    scanning.value = false
  }
}

onMounted(async () => {
  await loadOrders()
  offUpdates = subscribeUpdates(() => loadOrders())
})

onBeforeUnmount(() => {
  if (offUpdates) offUpdates()
})
</script>

<style scoped>
.station-form {
  margin-bottom: 16px;
}

.station-form-inner {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 4px 18px;
}

.station-form-inner :deep(.el-form-item) {
  margin-bottom: 10px;
}

.station-form-inner :deep(.el-form-item:last-child) {
  grid-column: 1 / -1;
}

.station-step {
  font-size: 20px !important;
}

.station-table {
  margin-top: 14px;
}

.station-card {
  margin-top: 16px;
}

.station-progress-text {
  display: inline-block;
  margin-top: 3px;
  color: #6e6a60;
  font-size: 11px;
}

@media (max-width: 1000px) {
  .station-form-inner {
    grid-template-columns: 1fr;
  }
}
</style>

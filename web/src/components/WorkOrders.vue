<template>
  <div class="page">
    <PageHeader title="工单执行" subtitle="计划 / 完成 / 工序进度 / FPY · 点击行查看工艺路线" icon="▤">
      <el-tag size="small" effect="dark" type="success" round>生产中 {{ summary.producing }}</el-tag>
    </PageHeader>

    <div class="kpi-grid">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">工单总数</div>
        <div class="value">{{ summary.total }}<span class="unit">个</span></div>
        <div class="kpi-hint">覆盖 {{ summary.lines }} 条产线</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">生产中</div>
        <div class="value">{{ summary.producing }}<span class="unit">个</span></div>
        <div class="kpi-hint">正在执行</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">已排产</div>
        <div class="value">{{ summary.planned }}<span class="unit">个</span></div>
        <div class="kpi-hint">待开始</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-slate">
        <div class="label">已完工</div>
        <div class="value">{{ summary.done }}<span class="unit">个</span></div>
        <div class="kpi-hint">已完成</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">完成 / 计划</div>
        <div class="value">{{ summary.doneQty }}<span class="unit">/ {{ summary.planQty }} pcs</span></div>
        <div class="kpi-hint">全部工单汇总</div>
      </div>
    </div>

    <el-card>
      <template #header>
        <div class="card-title-row">
          <span>工单列表</span>
          <div class="wo-header-actions">
            <span class="muted">共 {{ orders.length }} 个 · 点击行查看工单详情与工艺路线</span>
            <el-button v-if="canManage" type="primary" size="small" @click="openCreate">新增工单</el-button>
          </div>
        </div>
      </template>
      <el-table :data="orders" size="small" stripe @row-click="open" style="cursor:pointer;width:100%">
        <el-table-column prop="orderNo" label="工单号" min-width="170" />
        <el-table-column prop="productName" label="产品" min-width="190" />
        <el-table-column label="计划 / 完成" width="140" align="center">
          <template #default="{ row }">
            <span class="wo-qty">{{ row.planQty }} / {{ row.doneQty }}</span>
            <div class="muted" style="font-size:11px;line-height:1.4">板码 {{ row.boardCount || 0 }}</div>
          </template>
        </el-table-column>
        <el-table-column label="进度" min-width="170">
          <template #default="{ row }">
            <div class="wo-progress">
              <el-progress :percentage="percent(row)" :stroke-width="8" :show-text="false" :color="progressColor(row)" />
              <span class="wo-progress-text">{{ percent(row) }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="currentStep" label="当前工序" width="130">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.currentStep }}</el-tag>
            <el-tag v-if="row.productionMode === 'SCAN'" size="small" type="success" effect="plain" style="margin-left:4px">扫码</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fpy" label="FPY" width="110" sortable>
          <template #default="{ row }">
            <span v-if="Number(row.doneQty) > 0" class="wo-fpy" :class="fpyClass(row.fpy)">{{ row.fpy }}%</span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lineName" label="产线" width="90">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.lineName }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-drawer v-model="drawer" size="46%" :title="detail.order?.orderNo || '工单详情'">
      <template v-if="detail.order">
        <div class="wo-detail-head">
          <div>
            <div class="wo-detail-product">{{ detail.order.productName }}</div>
            <div class="muted">{{ detail.order.orderNo }} · {{ detail.order.lineName }} 线</div>
          </div>
          <div class="wo-detail-head-actions">
            <el-tag v-if="isScanMode" type="success" effect="plain">单板扫码</el-tag>
            <el-tag :type="statusType(detail.order.status)" effect="light">{{ detail.order.status }}</el-tag>
            <el-button v-if="canManage" size="small" @click="openEdit(detail.order)">编辑</el-button>
          </div>
        </div>

        <div class="wo-detail-progress">
          <el-progress :percentage="percent(detail.order)" :stroke-width="8" :show-text="false" :color="progressColor(detail.order)" />
          <div class="wo-detail-progress-text">
            {{ detail.order.doneQty }} / {{ detail.order.planQty }} pcs · FPY {{ detail.order.fpy }}%
          </div>
        </div>

        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="产品">{{ detail.order.productName }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="statusType(detail.order.status)">{{ detail.order.status }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="计划数量">{{ detail.order.planQty }}</el-descriptions-item>
          <el-descriptions-item label="完成数量">{{ detail.order.doneQty }}</el-descriptions-item>
          <el-descriptions-item label="生产模式">{{ isScanMode ? '单板扫码模式' : '数量报工模式' }}</el-descriptions-item>
          <el-descriptions-item label="已建板码">{{ detail.order.boardCount || 0 }} 块</el-descriptions-item>
          <el-descriptions-item label="当前工序">{{ detail.order.currentStep }}</el-descriptions-item>
          <el-descriptions-item label="FPY">{{ detail.order.fpy }}%</el-descriptions-item>
          <el-descriptions-item label="计划开始">{{ detail.order.plannedStart || '-' }}</el-descriptions-item>
          <el-descriptions-item label="计划结束">{{ detail.order.plannedEnd || '-' }}</el-descriptions-item>
        </el-descriptions>

        <div v-if="canManage" class="wo-admin-actions">
          <el-button
            v-if="detail.order.status === '生产中'"
            size="small"
            type="warning"
            plain
            :loading="statusChanging"
            @click="changeStatus('pause')"
          >暂停工单</el-button>
          <el-button
            v-if="detail.order.status === '暂停'"
            size="small"
            type="success"
            plain
            :loading="statusChanging"
            @click="changeStatus('resume')"
          >恢复生产</el-button>
          <span v-if="detail.order.status === '已排产'" class="muted">工单待首件检验，请到“防错执行”提交首件后开始生产</span>
          <span v-if="detail.order.status === '首件不合格'" class="wo-lock-tip">首件不合格，工单已锁定；重新完成首件检验并合格后恢复</span>
        </div>

        <div v-if="isScanMode" class="wo-report-box">
          <div class="wo-report-head">
            <span class="wo-report-title">单板扫码工单</span>
            <el-button size="small" type="primary" @click="goStation">查看过站监控</el-button>
          </div>
          <div class="muted">工人在小程序“扫码过站”中扫描板码过站；Web 端用于 WIP 监控和异常手动过站。完成数量由最终工序过站板数自动统计。</div>
        </div>

        <div v-else-if="canReport" class="wo-report-box">
          <div class="wo-report-head">
            <span class="wo-report-title">生产报工</span>
            <span class="muted">当前员工：{{ authState.user?.displayName }}（{{ authState.user?.workerNo }}）</span>
          </div>
          <div class="wo-report-row">
            <el-select v-model="reportStepCode" size="small" style="width: 130px" placeholder="报工工序">
              <el-option v-for="s in detail.steps" :key="s.stepCode" :label="s.stepName" :value="s.stepCode" />
            </el-select>
            <el-input-number v-model="reportQty" :min="1" :max="Math.max(1, remaining)" size="small" controls-position="right" />
            <el-button type="primary" size="small" :loading="reporting" @click="submitReport">提交报工</el-button>
            <span class="muted">剩余 {{ remaining }} pcs</span>
          </div>
          <el-alert v-if="reportMessage" :title="reportMessage" :type="reportSuccess ? 'success' : 'error'" :closable="false" show-icon style="margin-top:10px" />
        </div>

        <h4 style="margin:18px 0 10px">工艺路线 / 工序进度</h4>
        <el-timeline>
          <el-timeline-item
            v-for="s in detail.steps"
            :key="s.id"
            :timestamp="stepStatusText(s.status)"
            :type="s.status === 'DONE' ? 'success' : s.status === 'RUNNING' ? 'primary' : 'info'"
          >
            <div style="font-weight:700">{{ s.stepName }} <span class="muted">{{ s.stepCode }}</span></div>
            <div class="muted">设备：{{ s.equipmentCode }} · 进度：{{ s.progress }}%</div>
            <el-progress :percentage="Number(s.progress || 0)" :stroke-width="6" :show-text="false" style="margin-top:6px" />
          </el-timeline-item>
        </el-timeline>

        <h4 style="margin:18px 0 10px">最近报工</h4>
        <el-table v-if="detail.reports && detail.reports.length" :data="detail.reports" size="small" stripe>
          <el-table-column prop="workerName" label="报工人员" width="110" />
          <el-table-column prop="workerNo" label="工号" width="90" />
          <el-table-column label="工序" width="110">
            <template #default="{ row }">{{ stepNameOf(row.stepCode) }}</template>
          </el-table-column>
          <el-table-column prop="qty" label="数量" width="90" align="right" />
          <el-table-column label="时间">
            <template #default="{ row }">{{ formatTime(row.reportTime) }}</template>
          </el-table-column>
        </el-table>
        <div v-else class="muted">暂无报工记录</div>
      </template>
    </el-drawer>

    <el-dialog v-model="formDialog" :title="editingId ? '编辑工单' : '新增工单'" width="520px" @closed="resetForm">
      <el-form label-width="90px">
        <el-form-item label="工单号">
          <el-input v-model="form.orderNo" :disabled="Boolean(editingId)" placeholder="留空自动生成 WO-日期-序号" maxlength="64" />
        </el-form-item>
        <el-form-item label="产品名称">
          <el-input v-model="form.productName" placeholder="如：工控板 PCBA-CTRL-V2" />
        </el-form-item>
        <el-form-item label="计划数量">
          <el-input-number v-model="form.planQty" :min="1" :step="10" controls-position="right" />
        </el-form-item>
        <el-form-item label="产线">
          <el-input v-model="form.lineName" placeholder="SMT-1" />
        </el-form-item>
        <el-form-item label="计划开始">
          <el-date-picker v-model="form.plannedStart" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="可选" style="width: 100%" />
        </el-form-item>
        <el-form-item label="计划结束">
          <el-date-picker v-model="form.plannedEnd" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="可选" style="width: 100%" />
        </el-form-item>
        <el-form-item v-if="!editingId" label="复制 BOM">
          <el-select v-model="form.copyBomFrom" clearable placeholder="可从现有工单复制一份 BOM" style="width: 100%">
            <el-option v-for="o in orders" :key="o.id" :label="o.orderNo + ' · ' + o.productName" :value="o.id" />
          </el-select>
          <div class="wo-form-tip">新工单会带出相同的标准物料；不复制则后续需要手工维护 BOM。</div>
        </el-form-item>
        <el-form-item label="生产模式">
          <el-checkbox v-model="form.scanMode" :disabled="Boolean(editingId)">单板扫码模式</el-checkbox>
          <div class="wo-form-tip">
            开启后将按计划数量（{{ form.planQty }}）自动生成板码，生产时扫描板码过站；关闭则使用原来的数量报工。
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDialog = false">取消</el-button>
        <el-button type="primary" :loading="savingForm" @click="submitForm">{{ editingId ? '保存修改' : '创建工单' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api, { getWorkOrder, getWorkOrders, subscribeUpdates } from '../api'
import { authState } from '../auth'
import PageHeader from './PageHeader.vue'

const orders = ref([])
let offUpdates = null
const drawer = ref(false)
const detail = ref({ order: null, steps: [], reports: [] })
const reportQty = ref(1)
const reportStepCode = ref('')
const reporting = ref(false)
const reportMessage = ref('')
const reportSuccess = ref(false)
const formDialog = ref(false)
const editingId = ref(null)
const savingForm = ref(false)
const statusChanging = ref(false)
const form = reactive({
  orderNo: '',
  productName: '',
  planQty: 100,
  lineName: 'SMT-1',
  plannedStart: '',
  plannedEnd: '',
  copyBomFrom: null,
  scanMode: true
})

const remaining = computed(() => {
  const order = detail.value.order
  if (!order) return 0
  return Math.max(0, Number(order.planQty || 0) - Number(order.doneQty || 0))
})

const canManage = computed(() => ['ADMIN', 'QUALITY'].includes(authState.user?.role))
const isScanMode = computed(() => detail.value.order?.productionMode === 'SCAN')

const canReport = computed(() => {
  const user = authState.user
  const order = detail.value.order
  return Boolean(
    user?.workerNo &&
    ['ADMIN', 'OPERATOR'].includes(user.role) &&
    order &&
    order.productionMode !== 'SCAN' &&
    order.status === '生产中' &&
    remaining.value > 0
  )
})

const summary = computed(() => {
  const list = orders.value
  const total = list.length
  const producing = list.filter(o => o.status === '生产中').length
  const planned = list.filter(o => o.status === '已排产').length
  const done = list.filter(o => o.status === '已完工').length
  const planQty = list.reduce((s, o) => s + Number(o.planQty || 0), 0).toLocaleString()
  const doneQty = list.reduce((s, o) => s + Number(o.doneQty || 0), 0).toLocaleString()
  const lines = new Set(list.map(o => o.lineName).filter(Boolean)).size
  return { total, producing, planned, done, planQty, doneQty, lines }
})

function percent(row) {
  const plan = Number(row.planQty || 0)
  if (!plan) return 0
  return Math.min(100, Math.round((Number(row.doneQty || 0) / plan) * 100))
}

function progressColor(row) {
  const p = percent(row)
  if (p >= 80) return '#2a9383'
  if (p >= 50) return '#5b7fa8'
  return '#c08a3e'
}

function fpyClass(value) {
  const n = Number(value)
  if (n >= 98) return 'fpy-good'
  if (n >= 95) return 'fpy-warn'
  return 'fpy-bad'
}

function statusType(s) {
  if (s === '生产中') return 'success'
  if (s === '已排产') return 'warning'
  if (s === '暂停') return 'warning'
  if (s === '已完工') return 'info'
  if (s === '首件不合格') return 'danger'
  return 'info'
}

function stepStatusText(s) {
  if (s === 'DONE') return '已完成'
  if (s === 'RUNNING') return '进行中'
  if (s === 'PENDING') return '待执行'
  return s || '-'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

function stepNameOf(code) {
  if (!code) return '—'
  return detail.value.steps.find(s => s.stepCode === code)?.stepName || code
}

function defaultStepCode(data = detail.value) {
  const current = data.order?.currentStep
  return data.steps.find(s => s.stepName === current)?.stepCode
    || data.steps[0]?.stepCode
    || ''
}

async function refreshDetail() {
  const id = detail.value.order?.id
  if (!id) return
  const { data } = await getWorkOrder(id)
  detail.value = data
  if (!reportStepCode.value || !data.steps.some(s => s.stepCode === reportStepCode.value)) {
    reportStepCode.value = defaultStepCode(data)
  }
}

async function open(row) {
  drawer.value = true
  reportMessage.value = ''
  reportQty.value = 1
  const { data } = await getWorkOrder(row.id)
  detail.value = data
  reportStepCode.value = defaultStepCode(data)
}

async function submitReport() {
  if (!detail.value.order || !reportQty.value || Number(reportQty.value) <= 0) {
    reportSuccess.value = false
    reportMessage.value = '请输入大于 0 的报工数量'
    return
  }
  reporting.value = true
  reportMessage.value = ''
  try {
    const { data } = await api.post(`/workorders/${detail.value.order.id}/report`, {
      qty: Number(reportQty.value),
      stepCode: reportStepCode.value
    })
    reportSuccess.value = Boolean(data.success)
    reportMessage.value = data.message || (data.success ? '报工成功' : '报工失败')
    if (data.success) {
      ElMessage.success(reportMessage.value)
      reportQty.value = 1
      await load()
    } else {
      ElMessage.error(reportMessage.value)
    }
  } catch (e) {
    reportSuccess.value = false
    reportMessage.value = e.response?.data?.message || '报工失败'
    ElMessage.error(reportMessage.value)
  } finally {
    reporting.value = false
  }
}

async function load() {
  const { data } = await getWorkOrders()
  orders.value = data
  if (drawer.value && detail.value.order) {
    await refreshDetail()
  }
}

function resetForm() {
  editingId.value = null
  form.orderNo = ''
  form.productName = ''
  form.planQty = 100
  form.lineName = 'SMT-1'
  form.plannedStart = ''
  form.plannedEnd = ''
  form.copyBomFrom = null
  form.scanMode = true
}

function openCreate() {
  resetForm()
  formDialog.value = true
}

function openEdit(order) {
  editingId.value = order.id
  form.orderNo = order.orderNo || ''
  form.productName = order.productName || ''
  form.planQty = Number(order.planQty || 100)
  form.lineName = order.lineName || 'SMT-1'
  form.plannedStart = String(order.plannedStart || '').replace('T', ' ').slice(0, 19)
  form.plannedEnd = String(order.plannedEnd || '').replace('T', ' ').slice(0, 19)
  form.copyBomFrom = null
  form.scanMode = order.productionMode === 'SCAN'
  formDialog.value = true
}

async function submitForm() {
  if (!form.productName.trim()) {
    ElMessage.warning('请输入产品名称')
    return
  }
  if (!form.planQty || Number(form.planQty) < 1) {
    ElMessage.warning('计划数量必须大于 0')
    return
  }
  const wasEditing = Boolean(editingId.value)
  const payload = {
    orderNo: form.orderNo.trim(),
    productName: form.productName.trim(),
    planQty: Number(form.planQty),
    lineName: form.lineName.trim(),
    plannedStart: form.plannedStart || '',
    plannedEnd: form.plannedEnd || '',
    copyBomFrom: form.copyBomFrom || null,
    productionMode: form.scanMode ? 'SCAN' : 'QTY'
  }
  savingForm.value = true
  try {
    const { data } = wasEditing
      ? await api.put(`/workorders/${editingId.value}`, payload)
      : await api.post('/workorders', payload)
    if (!data.success) {
      ElMessage.error(data.message || '保存失败')
      return
    }
    ElMessage.success(data.message || (wasEditing ? '工单已更新' : '工单已创建'))
    formDialog.value = false
    await load()
    if (wasEditing) {
      await refreshDetail()
    } else if (data.order) {
      await open(data.order)
    }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '保存失败')
  } finally {
    savingForm.value = false
  }
}

function goStation() {
  const id = detail.value.order?.id
  if (!id) return
  const nosse = new URLSearchParams(window.location.search).has('nosse') ? '&nosse=1' : ''
  window.location.href = `/?page=station&orderId=${id}${nosse}`
}

async function changeStatus(action) {
  if (!detail.value.order) return
  statusChanging.value = true
  try {
    const { data } = await api.post(`/workorders/${detail.value.order.id}/${action}`)
    if (!data.success) {
      ElMessage.error(data.message || '操作失败')
      return
    }
    ElMessage.success(data.message || '状态已更新')
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '操作失败')
  } finally {
    statusChanging.value = false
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

<style scoped>
.wo-qty {
  font-weight: 700;
  color: #3a3832;
  font-variant-numeric: tabular-nums;
}

.wo-progress {
  display: flex;
  align-items: center;
  gap: 10px;
}

.wo-progress :deep(.el-progress) {
  flex: 1;
}

.wo-progress-text {
  width: 42px;
  text-align: right;
  color: #6e6a60;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.wo-fpy {
  font-weight: 700;
  font-size: 13px;
}

.wo-fpy.fpy-good { color: #15803d; }
.wo-fpy.fpy-warn { color: #b45309; }
.wo-fpy.fpy-bad { color: #dc2626; }

.wo-detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  margin-bottom: 14px;
  border-radius: 12px;
  background: linear-gradient(135deg, #eef6f2, #f8f5ef);
  border: 1px solid #dff3ee;
}

.wo-detail-product {
  font-size: 16px;
  font-weight: 700;
  color: #0b0c0e;
}

.wo-detail-progress {
  margin: 0 0 14px;
}

.wo-detail-progress-text {
  margin-top: 6px;
  color: #6e6a60;
  font-size: 12px;
}

.wo-report-box {
  margin-top: 16px;
  padding: 14px 16px;
  border-radius: 12px;
  border: 1px solid #bfeee3;
  background: linear-gradient(135deg, #eef6f2, #f8f5ef);
}

.wo-report-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 10px;
}

.wo-report-title {
  color: #0b0c0e;
  font-weight: 700;
  font-size: 14px;
}

.wo-report-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.wo-report-row :deep(.el-input-number) {
  width: 130px;
}

.wo-header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.wo-detail-head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.wo-admin-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin: 12px 0 2px;
}

.wo-lock-tip {
  color: #b91c1c;
  font-size: 12px;
}

.wo-form-tip {
  width: 100%;
  margin-top: 6px;
  color: #8c877c;
  font-size: 11px;
  line-height: 1.5;
}
</style>

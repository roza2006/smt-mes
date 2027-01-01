<template>
  <div class="page flow-page">
    <PageHeader title="防错执行" subtitle="上料防错 · 首件检验 · 工单锁定" icon="⚙">
      <el-tag size="small" effect="dark" type="success" round>错料记录自动留存</el-tag>
    </PageHeader>

    <div class="flow-context">
      <div class="context-item">
        <span>当前工单</span>
        <b>{{ selectedOrder?.orderNo || '-' }}</b>
      </div>
      <div class="context-item">
        <span>工单状态</span>
        <el-tag v-if="selectedOrder" size="small" :type="orderStatusType(selectedOrder.status)" effect="light">{{ selectedOrder.status }}</el-tag>
        <b v-else>-</b>
      </div>
      <div class="context-item">
        <span>BOM 项</span>
        <b>{{ bomItems.length }}</b>
      </div>
      <div class="context-item">
        <span>上料通过</span>
        <b>{{ materialCheckStatus.passed }}/{{ materialCheckStatus.total }}</b>
      </div>
      <div class="context-item">
        <span>首件记录</span>
        <b>{{ firstArticles.length }}</b>
      </div>
    </div>

    <el-alert v-if="selectedOrder?.status === '首件不合格'" class="flow-lock-alert"
              title="当前工单首件不合格，已锁定：请先在“首件检验”提交合格结果后再上料"
              type="error" show-icon :closable="false" />

    <el-tabs v-model="tab" class="flow-tabs">
      <el-tab-pane label="上料防错" name="material">
        <div class="two-col">
          <el-card class="flow-card">
            <template #header>
              <div class="card-title-row">
                <span>上料核对</span>
                <el-tag size="small" effect="plain" type="success">BOM 校验</el-tag>
              </div>
            </template>
            <el-form label-width="90px" size="small">
              <el-form-item label="工单">
                <el-select v-model="selectedOrderId" @change="loadOrderData" style="width:100%">
                  <el-option v-for="o in workOrders" :key="o.id" :label="o.orderNo + ' · ' + o.productName" :value="o.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="设备">
                <el-select v-model="equipmentCode" @change="onEquipmentChange" style="width:100%">
                  <el-option v-for="e in equipmentOptions" :key="e" :label="e" :value="e" />
                </el-select>
              </el-form-item>
              <el-form-item label="Slot">
                <el-select v-model="slotNo" style="width:100%">
                  <el-option v-for="s in slotOptions" :key="s" :label="s" :value="s" />
                </el-select>
              </el-form-item>
              <el-form-item label="应配料盘">
                <el-tag type="success" effect="plain">{{ expectedBatch || '请选择设备和 Slot' }}</el-tag>
                <span class="muted" style="margin-left:8px">{{ expectedMaterial }}</span>
              </el-form-item>
              <el-form-item label="实际料盘">
                <el-input v-model="actualBatch" placeholder="扫码/输入料盘批次" />
              </el-form-item>
              <el-form-item label="操作员">
                <div class="flow-user">
                  <span>{{ authState.user?.displayName || '-' }}</span>
                  <span class="muted">{{ authState.user?.workerNo || '' }} · 当前登录</span>
                </div>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="checkMaterial">上料核对</el-button>
              </el-form-item>
            </el-form>
            <el-alert v-if="materialResult" :title="materialResult.message" :type="materialResult.passed ? 'success' : 'error'" show-icon :closable="false" />
          </el-card>

          <el-card class="flow-card">
            <template #header>
              <div class="card-title-row">
                <span>本工单最近上料记录</span>
                <el-tag size="small" effect="plain">{{ materialSetups.length }} 条</el-tag>
              </div>
            </template>
            <el-table :data="materialSetups.slice(0, 8)" size="small" border stripe>
              <el-table-column prop="equipmentCode" label="设备" width="110" />
              <el-table-column prop="slotNo" label="Slot" width="60" />
              <el-table-column prop="batchNo" label="批次" min-width="140" />
              <el-table-column prop="checkResult" label="结果" width="70">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.checkResult === '通过' ? 'success' : 'danger'" effect="light" disable-transitions>{{ row.checkResult }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="operator" label="操作员" width="80" />
              <el-table-column prop="setupTime" label="时间" width="155" />
            </el-table>
          </el-card>
        </div>

        <el-card class="flow-card" style="margin-top:14px">
          <template #header>
            <div class="card-title-row">
              <span>本工单上料核对清单</span>
              <el-tag size="small" :type="materialCheckStatus.allPassed ? 'success' : 'warning'" effect="light">
                已通过 {{ materialCheckStatus.passed }}/{{ materialCheckStatus.total }}
              </el-tag>
            </div>
          </template>
          <el-alert
            v-if="materialCheckStatus.total > 0 && !materialCheckStatus.allPassed"
            type="warning"
            :closable="false"
            show-icon
            :title="'还有 ' + (materialCheckStatus.total - materialCheckStatus.passed) + ' 项上料未核对通过'"
            description="单板扫码工单要求全部 BOM 项核对通过后才能提交首件和扫码过站；请逐项点击“核对此项”后再执行上料核对。"
            style="margin-bottom: 12px"
          />
          <div v-if="materialCheckStatus.total === 0" class="muted">该工单还没有 BOM 标准，无法进行上料防错。</div>
          <el-table v-else :data="materialCheckStatus.items" size="small" border stripe>
            <el-table-column prop="equipmentCode" label="设备" min-width="135" />
            <el-table-column prop="slotNo" label="Slot" width="70" />
            <el-table-column prop="expectedBatchNo" label="应配料盘" min-width="150" />
            <el-table-column prop="materialName" label="物料" min-width="140" />
            <el-table-column label="最近核对" min-width="150">
              <template #default="{ row }">
                <span v-if="row.latestBatchNo">{{ row.latestBatchNo }}</span>
                <span v-else class="muted">—</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag v-if="row.checkPassed" size="small" type="success" effect="light">通过</el-tag>
                <el-tag v-else-if="row.latestResult" size="small" type="danger" effect="light">{{ row.checkStatus }}</el-tag>
                <el-tag v-else size="small" type="info" effect="light">未核对</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button link type="primary" @click="pickBomItem(row)">核对此项</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="首件检验" name="first">
        <div class="two-col">
          <el-card class="flow-card">
            <template #header>
              <div class="card-title-row">
                <span>首件检验</span>
                <el-tag size="small" effect="plain" type="warning">锁定工单</el-tag>
              </div>
            </template>
            <el-form label-width="90px" size="small">
              <el-form-item label="工单">
                <el-select v-model="selectedOrderId" @change="loadOrderData" style="width:100%">
                  <el-option v-for="o in workOrders" :key="o.id" :label="o.orderNo + ' · ' + o.productName" :value="o.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="板码">
                <el-input v-model="firstBoardSn" placeholder="首件板码" />
              </el-form-item>
              <el-form-item label="检验设备">
                <el-input v-model="firstEquipment" />
              </el-form-item>
              <el-form-item label="结果">
                <el-radio-group v-model="firstResult">
                  <el-radio label="合格">合格</el-radio>
                  <el-radio label="不合格">不合格</el-radio>
                </el-radio-group>
              </el-form-item>
              <el-form-item label="检验员">
                <div class="flow-user">
                  <span>{{ authState.user?.displayName || '-' }}</span>
                  <span class="muted">{{ authState.user?.workerNo || '' }} · 当前登录</span>
                </div>
              </el-form-item>
              <el-form-item label="备注">
                <el-input v-model="firstRemark" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="submitFirst">提交首件检验</el-button>
              </el-form-item>
            </el-form>
            <el-alert v-if="firstResultMessage" :title="firstResultMessage" :type="firstResultSuccess ? 'success' : 'error'" show-icon :closable="false" />
          </el-card>

          <el-card class="flow-card">
            <template #header>
              <div class="card-title-row">
                <span>首件记录</span>
                <el-tag size="small" effect="plain">{{ firstArticles.length }} 条</el-tag>
              </div>
            </template>
            <el-table :data="firstArticles" size="small" border stripe>
              <el-table-column prop="boardSn" label="板码" min-width="150" />
              <el-table-column prop="equipmentCode" label="设备" width="110" />
              <el-table-column prop="result" label="结果" width="70">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.result === '合格' ? 'success' : 'danger'" effect="light" disable-transitions>{{ row.result }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="inspector" label="检验员" width="80" />
              <el-table-column prop="remark" label="备注" min-width="160" />
              <el-table-column prop="checkTime" label="时间" width="155" />
            </el-table>
          </el-card>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import axios, { subscribeUpdates } from '../api'
import { authState } from '../auth'
import PageHeader from './PageHeader.vue'

const tab = ref('material')
const workOrders = ref([])
const selectedOrderId = ref(1)
const bomItems = ref([])
const materialSetups = ref([])
const firstArticles = ref([])
const equipmentCode = ref('')
const slotNo = ref('')
const actualBatch = ref('')
const materialResult = ref(null)
const materialCheckStatus = ref({ items: [], total: 0, passed: 0, failed: 0, pending: 0, allPassed: false })
const firstBoardSn = ref('SN-20261226-0001')
const firstEquipment = ref('EQ-AOI-01')
const firstResult = ref('合格')
const firstRemark = ref('首件检验通过')
const firstResultMessage = ref('')
const firstResultSuccess = ref(false)
let offUpdates = null

const selectedOrder = computed(() => workOrders.value.find(o => o.id === selectedOrderId.value))
const equipmentOptions = computed(() => [...new Set(bomItems.value.map(x => x.equipmentCode))])
const slotOptions = computed(() => bomItems.value.filter(x => x.equipmentCode === equipmentCode.value).map(x => x.slotNo))
const currentBom = computed(() => bomItems.value.find(x => x.equipmentCode === equipmentCode.value && x.slotNo === slotNo.value))
const expectedBatch = computed(() => currentBom.value?.expectedBatchNo || '')
const expectedMaterial = computed(() => currentBom.value?.materialName || '')

function orderStatusType(s) {
  if (s === '生产中') return 'success'
  if (s === '已排产') return 'warning'
  if (s === '已完工') return 'info'
  if (s === '首件不合格') return 'danger'
  return 'info'
}

function onEquipmentChange() {
  slotNo.value = ''
  const first = bomItems.value.find(x => x.equipmentCode === equipmentCode.value)
  if (first) {
    slotNo.value = first.slotNo
    actualBatch.value = first.expectedBatchNo
  }
}

async function loadOrders() {
  const { data } = await axios.get('/workorders')
  workOrders.value = data
}

async function loadOrderData() {
  const [b, s, f, m] = await Promise.all([
    axios.get(`/bom/${selectedOrderId.value}`),
    axios.get('/material-checks', { params: { workOrderId: selectedOrderId.value } }),
    axios.get('/first-articles', { params: { workOrderId: selectedOrderId.value } }),
    axios.get('/material-checks/status', { params: { workOrderId: selectedOrderId.value } })
  ])
  bomItems.value = b.data
  materialSetups.value = s.data
  firstArticles.value = f.data
  materialCheckStatus.value = m.data
  if (!equipmentCode.value && bomItems.value.length) {
    equipmentCode.value = bomItems.value[0].equipmentCode
  }
  if (!slotNo.value && bomItems.value.length) {
    slotNo.value = bomItems.value[0].slotNo
  }
  const current = currentBom.value
  if (current) actualBatch.value = current.expectedBatchNo
}

async function checkMaterial() {
  materialResult.value = null
  if (!actualBatch.value.trim()) {
    materialResult.value = { passed: false, message: '请输入实际料盘批次' }
    return
  }
  const { data } = await axios.post('/material-checks', {
    workOrderId: selectedOrderId.value,
    equipmentCode: equipmentCode.value,
    slotNo: slotNo.value,
    batchNo: actualBatch.value.trim()
  })
  materialResult.value = data
  const { data: setups } = await axios.get('/material-checks', { params: { workOrderId: selectedOrderId.value } })
  materialSetups.value = setups
  const { data: status } = await axios.get('/material-checks/status', { params: { workOrderId: selectedOrderId.value } })
  materialCheckStatus.value = status
}

function pickBomItem(row) {
  equipmentCode.value = row.equipmentCode
  slotNo.value = row.slotNo
  actualBatch.value = row.expectedBatchNo || ''
}

async function submitFirst() {
  firstResultMessage.value = ''
  const { data } = await axios.post('/first-articles', {
    workOrderId: selectedOrderId.value,
    boardSn: firstBoardSn.value,
    equipmentCode: firstEquipment.value,
    result: firstResult.value,
    remark: firstRemark.value
  })
  firstResultMessage.value = data.message
  firstResultSuccess.value = Boolean(data.success)
  if (data.success) {
    await loadOrders()
    await loadOrderData()
  }
}

onMounted(async () => {
  await loadOrders()
  await loadOrderData()
  offUpdates = subscribeUpdates(async () => {
    await loadOrders()
    await loadOrderData()
  })
})

onBeforeUnmount(() => {
  if (offUpdates) offUpdates()
})
</script>

<style scoped>
.flow-context {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
}

.context-item {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 12px 14px;
  border-radius: 12px;
  background: linear-gradient(180deg, #ffffff 0%, #fffdf9 100%);
  border: 1px solid #efeae0;
  box-shadow: 0 2px 10px rgba(15, 23, 42, 0.03);
}

.context-item span {
  color: #8c877c;
  font-size: 12px;
}

.context-item b {
  color: #0b0c0e;
  font-size: 15px;
  font-weight: 700;
  word-break: break-all;
}

.flow-lock-alert {
  margin-bottom: 14px;
}

.flow-tabs :deep(.el-tabs__header) {
  margin-bottom: 14px;
}

.flow-tabs :deep(.el-tabs__item) {
  height: 42px;
  font-size: 14px;
  font-weight: 600;
}

.flow-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 2px;
  background: #e5dfd4;
}

.flow-card {
  border-top: 3px solid #bfeee3;
}

.flow-user {
  display: flex;
  align-items: baseline;
  gap: 8px;
  color: #0b0c0e;
  font-weight: 600;
}

@media (max-width: 1200px) {
  .flow-context { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}

@media (max-width: 700px) {
  .flow-context { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>

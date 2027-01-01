<template>
  <div class="page">
    <PageHeader title="基础数据" subtitle="设备 / 物料批次 / 上料记录 / 人员 / BOM 标准" icon="▣">
      <el-tag size="small" effect="dark" type="success" round>主数据维护</el-tag>
    </PageHeader>

    <div class="kpi-grid">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">设备总数</div>
        <div class="value">{{ equipment.length }}<span class="unit">台</span></div>
        <div class="kpi-hint">运行 {{ summary.running }} 台</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">物料批次</div>
        <div class="value">{{ materials.length }}<span class="unit">批</span></div>
        <div class="kpi-hint">使用中 {{ summary.inUse }} 批</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">上料记录</div>
        <div class="value">{{ setups.length }}<span class="unit">条</span></div>
        <div class="kpi-hint">校验通过 {{ summary.passed }} 条</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">人员</div>
        <div class="value">{{ workers.length }}<span class="unit">人</span></div>
        <div class="kpi-hint">{{ summary.teams }} 个班组</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-red">
        <div class="label">设备报警</div>
        <div class="value">{{ summary.alarm }}<span class="unit">台</span></div>
        <div class="kpi-hint">状态 ALARM</div>
      </div>
    </div>

    <el-card>
      <template #header>
        <div class="card-title-row">
          <span>主数据列表</span>
          <span class="muted">支持新增、编辑、删除；被业务记录引用的数据会自动保护</span>
        </div>
      </template>
      <el-tabs v-model="active">
        <el-tab-pane name="equipment">
          <template #label>
            <span class="tab-label">设备 <el-tag size="small" effect="plain" round>{{ equipment.length }}</el-tag></span>
          </template>
          <div class="base-toolbar">
            <span class="muted">新设备会自动生成 3D 坐标；已有 BOM/工序/上料引用的设备不能删除</span>
            <el-button type="primary" size="small" @click="openDialog('equipment')">新增设备</el-button>
          </div>
          <el-table :data="equipment" size="small" border stripe>
            <el-table-column prop="code" label="设备编码" width="140" />
            <el-table-column prop="name" label="名称" min-width="160" />
            <el-table-column prop="type" label="类型" width="90">
              <template #default="{ row }">
                <el-tag size="small" effect="plain">{{ row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="equipStatusType(row.status)" effect="light">{{ equipStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="currentWorkOrder" label="当前工单" width="170" />
            <el-table-column prop="progress" label="进度" min-width="150">
              <template #default="{ row }">
                <div class="base-progress">
                  <el-progress :percentage="Number(row.progress || 0)" :stroke-width="6" :show-text="false" />
                  <span class="base-progress-text">{{ row.progress || 0 }}%</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openDialog('equipment', row)">编辑</el-button>
                <el-button link type="danger" @click="removeRow('equipment', row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane name="materials">
          <template #label>
            <span class="tab-label">物料批次 <el-tag size="small" effect="plain" round>{{ materials.length }}</el-tag></span>
          </template>
          <div class="base-toolbar">
            <span class="muted">被单板、上料记录或 BOM 引用的批次不能删除</span>
            <el-button type="primary" size="small" @click="openDialog('material')">新增物料批次</el-button>
          </div>
          <el-table :data="materials" size="small" border stripe>
            <el-table-column prop="batchNo" label="批次" width="160" />
            <el-table-column prop="materialCode" label="物料编码" width="140" />
            <el-table-column prop="materialName" label="名称" min-width="180" />
            <el-table-column prop="supplier" label="供应商" width="110" />
            <el-table-column prop="qty" label="数量" width="90" align="right" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="materialStatusType(row.status)" effect="light">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openDialog('material', row)">编辑</el-button>
                <el-button link type="danger" @click="removeRow('material', row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane name="setups">
          <template #label>
            <span class="tab-label">上料记录 <el-tag size="small" effect="plain" round>{{ setups.length }}</el-tag></span>
          </template>
          <el-table :data="setups" size="small" border stripe>
            <el-table-column prop="workOrderId" label="工单ID" width="80" />
            <el-table-column prop="equipmentCode" label="设备" width="140" />
            <el-table-column prop="slotNo" label="Slot" width="70" />
            <el-table-column prop="batchNo" label="料盘批次" width="160" />
            <el-table-column prop="materialName" label="物料" min-width="180" />
            <el-table-column prop="checkResult" label="核对" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.checkResult === '通过' ? 'success' : 'danger'" effect="light">{{ row.checkResult }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="operator" label="操作员" width="80" />
            <el-table-column prop="setupTime" label="时间" width="160" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane name="workers">
          <template #label>
            <span class="tab-label">人员 <el-tag size="small" effect="plain" round>{{ workers.length }}</el-tag></span>
          </template>
          <div class="base-toolbar">
            <span class="muted">已绑定登录账号、绩效或报工记录的员工不能删除</span>
            <el-button type="primary" size="small" @click="openDialog('worker')">新增人员</el-button>
          </div>
          <el-table :data="workers" size="small" border stripe>
            <el-table-column prop="workerNo" label="工号" width="90" />
            <el-table-column prop="name" label="姓名" min-width="120" />
            <el-table-column prop="role" label="岗位" min-width="140">
              <template #default="{ row }">
                <el-tag size="small" effect="plain">{{ row.role }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="shift" label="班次" width="90">
              <template #default="{ row }">
                <el-tag size="small" :type="row.shift === 'A班' ? 'success' : 'warning'" effect="light">{{ row.shift }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="team" label="班组" min-width="120" />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openDialog('worker', row)">编辑</el-button>
                <el-button link type="danger" @click="removeRow('worker', row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane name="bom">
          <template #label>
            <span class="tab-label">BOM 标准 <el-tag size="small" effect="plain" round>{{ bomItems.length }}</el-tag></span>
          </template>
          <div class="base-toolbar">
            <el-select v-model="bomOrderId" placeholder="选择工单" style="width: 300px" @change="loadBom">
              <el-option v-for="o in workOrders" :key="o.id" :label="o.orderNo + ' · ' + o.productName" :value="o.id" />
            </el-select>
            <el-button type="primary" size="small" :disabled="!bomOrderId || !equipment.length || !materials.length" @click="openDialog('bom')">新增 BOM 项</el-button>
            <span class="muted">上料核对会按这里的设备 / Slot / 应配料盘校验</span>
          </div>
          <el-table :data="bomItems" size="small" border stripe>
            <el-table-column prop="equipmentCode" label="设备" width="140" />
            <el-table-column prop="slotNo" label="Slot" width="80" />
            <el-table-column prop="expectedBatchNo" label="应配料盘批次" width="160" />
            <el-table-column prop="materialName" label="物料" min-width="180" />
            <el-table-column prop="expectedMaterialCode" label="物料编码" width="140" />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openDialog('bom', row)">编辑</el-button>
                <el-button link type="danger" @click="removeRow('bom', row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="dialog" :title="dialogTitle" width="560px" @closed="resetForm">
      <el-form label-width="100px">
        <template v-if="dialogType === 'equipment'">
          <el-form-item label="设备编码">
            <el-input v-model="form.code" :disabled="Boolean(editingId)" placeholder="如 EQ-TEST-01" />
          </el-form-item>
          <el-form-item label="设备名称">
            <el-input v-model="form.name" placeholder="如 测试设备" />
          </el-form-item>
          <el-form-item label="设备类型">
            <el-select v-model="form.type" style="width: 100%">
              <el-option v-for="t in equipTypes" :key="t" :label="t" :value="t" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option v-for="s in equipStatuses" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
          <el-form-item label="当前工单">
            <el-input v-model="form.currentWorkOrder" placeholder="可留空" />
          </el-form-item>
          <el-form-item label="进度">
            <el-input-number v-model="form.progress" :min="0" :max="100" />
          </el-form-item>
          <el-form-item label="报警数">
            <el-input-number v-model="form.alertCount" :min="0" />
          </el-form-item>
        </template>

        <template v-else-if="dialogType === 'material'">
          <el-form-item label="批次号">
            <el-input v-model="form.batchNo" :disabled="Boolean(editingId)" placeholder="如 RES-20261228-01" />
          </el-form-item>
          <el-form-item label="物料编码">
            <el-input v-model="form.materialCode" placeholder="如 RES-10K" />
          </el-form-item>
          <el-form-item label="物料名称">
            <el-input v-model="form.materialName" placeholder="如 贴片电阻 10kΩ" />
          </el-form-item>
          <el-form-item label="供应商">
            <el-input v-model="form.supplier" placeholder="如 合作供应商" />
          </el-form-item>
          <el-form-item label="入库时间">
            <el-date-picker v-model="form.incomingDate" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="可选" style="width: 100%" />
          </el-form-item>
          <el-form-item label="数量">
            <el-input-number v-model="form.qty" :min="0" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.materialStatus" style="width: 100%">
              <el-option v-for="s in materialStatuses" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
        </template>

        <template v-else-if="dialogType === 'worker'">
          <el-form-item label="工号">
            <el-input v-model="form.workerNo" :disabled="Boolean(editingId)" placeholder="如 W006" />
          </el-form-item>
          <el-form-item label="姓名">
            <el-input v-model="form.name" placeholder="员工姓名" />
          </el-form-item>
          <el-form-item label="岗位">
            <el-select v-model="form.role" style="width: 100%">
              <el-option v-for="r in workerRoles" :key="r" :label="r" :value="r" />
            </el-select>
          </el-form-item>
          <el-form-item label="班次">
            <el-select v-model="form.shift" style="width: 100%">
              <el-option label="A班" value="A班" />
              <el-option label="B班" value="B班" />
            </el-select>
          </el-form-item>
          <el-form-item label="班组">
            <el-input v-model="form.team" placeholder="如 贴片一组" />
          </el-form-item>
        </template>

        <template v-else-if="dialogType === 'bom'">
          <el-form-item label="工单">
            <el-select v-model="form.workOrderId" :disabled="Boolean(editingId)" style="width: 100%">
              <el-option v-for="o in workOrders" :key="o.id" :label="o.orderNo + ' · ' + o.productName" :value="o.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="设备">
            <el-select v-model="form.equipmentCode" style="width: 100%">
              <el-option v-for="e in equipment" :key="e.code" :label="e.code + ' · ' + e.name" :value="e.code" />
            </el-select>
          </el-form-item>
          <el-form-item label="Slot">
            <el-input v-model="form.slotNo" placeholder="如 F4" />
          </el-form-item>
          <el-form-item label="应配料盘">
            <el-select v-model="form.expectedBatchNo" style="width: 100%" @change="onBomBatchChange">
              <el-option v-for="m in materials" :key="m.batchNo" :label="m.batchNo + ' · ' + m.materialName" :value="m.batchNo" />
            </el-select>
          </el-form-item>
          <el-form-item label="物料名称">
            <el-input v-model="form.bomMaterialName" />
          </el-form-item>
          <el-form-item label="物料编码">
            <el-input v-model="form.expectedMaterialCode" />
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api, { getEquipment, getMaterials, getMaterialSetups, getWorkers, getWorkOrders, subscribeUpdates } from '../api'
import PageHeader from './PageHeader.vue'

const equipTypes = ['印刷', '检测', '贴片', '焊接', '测试', '其他']
const equipStatuses = ['RUNNING', 'ALARM', 'IDLE', 'MAINTENANCE']
const materialStatuses = ['使用中', '待检', '已报废']
const workerRoles = ['操作员', '质检员', '返修员', '班组长']

const active = ref('equipment')
const equipment = ref([])
const materials = ref([])
const setups = ref([])
const workers = ref([])
const workOrders = ref([])
const bomItems = ref([])
const bomOrderId = ref(null)
const dialog = ref(false)
const dialogType = ref('equipment')
const editingId = ref(null)
const saving = ref(false)
let offUpdates = null

const form = reactive({
  code: '',
  name: '',
  type: '其他',
  status: 'RUNNING',
  currentWorkOrder: '',
  progress: 0,
  alertCount: 0,
  batchNo: '',
  materialCode: '',
  materialName: '',
  supplier: '',
  incomingDate: '',
  qty: 0,
  materialStatus: '使用中',
  workerNo: '',
  role: '操作员',
  shift: 'A班',
  team: '',
  workOrderId: null,
  equipmentCode: '',
  slotNo: '',
  expectedBatchNo: '',
  bomMaterialName: '',
  expectedMaterialCode: ''
})

const typeLabels = {
  equipment: '设备',
  material: '物料批次',
  worker: '人员',
  bom: 'BOM 项'
}

const dialogTitle = computed(() => `${editingId.value ? '编辑' : '新增'}${typeLabels[dialogType.value] || ''}`)

const summary = computed(() => ({
  running: equipment.value.filter(e => e.status === 'RUNNING').length,
  alarm: equipment.value.filter(e => e.status === 'ALARM').length,
  inUse: materials.value.filter(m => m.status === '使用中').length,
  passed: setups.value.filter(s => s.checkResult === '通过').length,
  teams: new Set(workers.value.map(w => w.team).filter(Boolean)).size
}))

function equipStatusText(s) {
  if (s === 'RUNNING') return '运行'
  if (s === 'ALARM') return '报警'
  if (s === 'IDLE') return '待机'
  if (s === 'MAINTENANCE') return '维修'
  return s || '-'
}

function equipStatusType(s) {
  if (s === 'RUNNING') return 'success'
  if (s === 'ALARM') return 'danger'
  if (s === 'IDLE') return 'warning'
  if (s === 'MAINTENANCE') return 'info'
  return 'info'
}

function materialStatusType(s) {
  if (s === '使用中') return 'success'
  if (s === '已报废') return 'danger'
  return 'info'
}

function resetForm() {
  editingId.value = null
  Object.assign(form, {
    code: '',
    name: '',
    type: '其他',
    status: 'RUNNING',
    currentWorkOrder: '',
    progress: 0,
    alertCount: 0,
    batchNo: '',
    materialCode: '',
    materialName: '',
    supplier: '',
    incomingDate: '',
    qty: 0,
    materialStatus: '使用中',
    workerNo: '',
    role: '操作员',
    shift: 'A班',
    team: '',
    workOrderId: null,
    equipmentCode: '',
    slotNo: '',
    expectedBatchNo: '',
    bomMaterialName: '',
    expectedMaterialCode: ''
  })
}

function openDialog(type, row) {
  resetForm()
  dialogType.value = type
  if (row) {
    editingId.value = row.id
    if (type === 'equipment') {
      form.code = row.code
      form.name = row.name
      form.type = row.type || '其他'
      form.status = row.status || 'RUNNING'
      form.currentWorkOrder = row.currentWorkOrder || ''
      form.progress = Number(row.progress || 0)
      form.alertCount = Number(row.alertCount || 0)
    } else if (type === 'material') {
      form.batchNo = row.batchNo
      form.materialCode = row.materialCode || ''
      form.materialName = row.materialName || ''
      form.supplier = row.supplier || ''
      form.incomingDate = String(row.incomingDate || '').replace('T', ' ').slice(0, 19)
      form.qty = Number(row.qty || 0)
      form.materialStatus = row.status || '使用中'
    } else if (type === 'worker') {
      form.workerNo = row.workerNo
      form.name = row.name
      form.role = row.role || '操作员'
      form.shift = row.shift || 'A班'
      form.team = row.team || ''
    } else if (type === 'bom') {
      form.workOrderId = row.workOrderId
      form.equipmentCode = row.equipmentCode
      form.slotNo = row.slotNo
      form.expectedBatchNo = row.expectedBatchNo
      form.bomMaterialName = row.materialName || ''
      form.expectedMaterialCode = row.expectedMaterialCode || ''
    }
  } else if (type === 'bom') {
    form.workOrderId = bomOrderId.value || workOrders.value[0]?.id || null
    form.equipmentCode = equipment.value[0]?.code || ''
    form.expectedBatchNo = materials.value[0]?.batchNo || ''
    onBomBatchChange()
  }
  dialog.value = true
}

function onBomBatchChange() {
  const batch = materials.value.find(m => m.batchNo === form.expectedBatchNo)
  if (batch) {
    form.bomMaterialName = batch.materialName || ''
    form.expectedMaterialCode = batch.materialCode || ''
  }
}

async function submit() {
  const type = dialogType.value
  if (type === 'equipment' && (!form.code.trim() || !form.name.trim())) {
    ElMessage.warning('设备编码和名称不能为空')
    return
  }
  if (type === 'material' && (!form.batchNo.trim() || !form.materialName.trim())) {
    ElMessage.warning('批次号和物料名称不能为空')
    return
  }
  if (type === 'worker' && (!form.workerNo.trim() || !form.name.trim())) {
    ElMessage.warning('工号和姓名不能为空')
    return
  }
  if (type === 'bom' && (!form.workOrderId || !form.equipmentCode || !form.slotNo.trim() || !form.expectedBatchNo)) {
    ElMessage.warning('工单、设备、Slot 和应配料盘不能为空')
    return
  }

  let request
  if (type === 'equipment') {
    const payload = {
      code: form.code.trim().toUpperCase(),
      name: form.name.trim(),
      type: form.type,
      status: form.status,
      currentWorkOrder: form.currentWorkOrder,
      progress: Number(form.progress || 0),
      alertCount: Number(form.alertCount || 0)
    }
    request = editingId.value
      ? api.put(`/equipment/${editingId.value}`, payload)
      : api.post('/equipment', payload)
  } else if (type === 'material') {
    const payload = {
      batchNo: form.batchNo.trim(),
      materialCode: form.materialCode.trim(),
      materialName: form.materialName.trim(),
      supplier: form.supplier.trim(),
      incomingDate: form.incomingDate || '',
      qty: Number(form.qty || 0),
      status: form.materialStatus
    }
    request = editingId.value
      ? api.put(`/materials/${editingId.value}`, payload)
      : api.post('/materials', payload)
  } else if (type === 'worker') {
    const payload = {
      workerNo: form.workerNo.trim().toUpperCase(),
      name: form.name.trim(),
      role: form.role,
      shift: form.shift,
      team: form.team.trim()
    }
    request = editingId.value
      ? api.put(`/workers/${editingId.value}`, payload)
      : api.post('/workers', payload)
  } else {
    const payload = {
      workOrderId: form.workOrderId,
      equipmentCode: form.equipmentCode,
      slotNo: form.slotNo.trim(),
      expectedBatchNo: form.expectedBatchNo,
      materialName: form.bomMaterialName.trim(),
      expectedMaterialCode: form.expectedMaterialCode.trim()
    }
    request = editingId.value
      ? api.put(`/bom-items/${editingId.value}`, payload)
      : api.post('/bom-items', payload)
  }

  saving.value = true
  try {
    const { data } = await request
    if (!data.success) {
      ElMessage.error(data.message || '保存失败')
      return
    }
    const bomOrder = type === 'bom' ? form.workOrderId : null
    ElMessage.success(data.message || '保存成功')
    dialog.value = false
    if (bomOrder) bomOrderId.value = bomOrder
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeRow(type, row) {
  const label = typeLabels[type] || ''
  const name = type === 'equipment' ? row.name : type === 'material' ? row.materialName : type === 'worker' ? row.name : `${row.equipmentCode} / ${row.slotNo}`
  try {
    await ElMessageBox.confirm(`确定删除${label}「${name}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  let request
  if (type === 'equipment') request = api.delete(`/equipment/${row.id}`)
  else if (type === 'material') request = api.delete(`/materials/${row.id}`)
  else if (type === 'worker') request = api.delete(`/workers/${row.id}`)
  else request = api.delete(`/bom-items/${row.id}`)
  try {
    const { data } = await request
    if (!data.success) {
      ElMessage.error(data.message || '删除失败')
      return
    }
    ElMessage.success(data.message || '已删除')
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '删除失败')
  }
}

async function loadBom() {
  if (!bomOrderId.value) {
    bomItems.value = []
    return
  }
  const { data } = await api.get(`/bom/${bomOrderId.value}`)
  bomItems.value = data || []
}

async function load() {
  const [e, m, s, w, o] = await Promise.all([
    getEquipment(),
    getMaterials(),
    getMaterialSetups(),
    getWorkers(),
    getWorkOrders()
  ])
  equipment.value = e.data
  materials.value = m.data
  setups.value = s.data
  workers.value = w.data
  workOrders.value = o.data
  if (!bomOrderId.value || !workOrders.value.some(item => item.id === bomOrderId.value)) {
    bomOrderId.value = workOrders.value.find(item => item.id === 1)?.id
      || workOrders.value[0]?.id
      || null
  }
  await loadBom()
}

onMounted(async () => {
  await load()
  offUpdates = subscribeUpdates(() => load())
})

onBeforeUnmount(() => {
  if (offUpdates) offUpdates()
})
</script>

<style scoped>
.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.base-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.base-progress {
  display: flex;
  align-items: center;
  gap: 8px;
}

.base-progress :deep(.el-progress) {
  flex: 1;
}

.base-progress-text {
  width: 38px;
  text-align: right;
  color: #6e6a60;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}
</style>

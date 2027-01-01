<template>
  <div class="page">
    <PageHeader title="质量追溯" subtitle="一物一码 · 单板全链路履历 · 批次影响反查" icon="⌕">
      <el-tag size="small" effect="dark" type="success" round>板码 {{ boards.length }}</el-tag>
      <el-tag size="small" effect="dark" round>批次 {{ batches.length }}</el-tag>
    </PageHeader>

    <div class="two-col">
      <el-card class="trace-search trace-search-board">
        <template #header>
          <div class="card-title-row">
            <span><span class="trace-icon">⌕</span> 单板追溯</span>
            <el-tag size="small" effect="plain" type="success">正向 / 反向</el-tag>
          </div>
        </template>
        <div class="trace-actions">
          <el-select v-model="selectedSn" filterable placeholder="选择板码" style="width: 260px">
            <el-option v-for="b in boards" :key="b.boardSn" :label="b.boardSn + ' · ' + b.status" :value="b.boardSn" />
          </el-select>
          <el-button type="primary" @click="loadTrace" :loading="loadingTrace">追溯</el-button>
          <span class="muted">按单件码查全部料盘、工序、设备、人员、检验和返修记录</span>
        </div>
      </el-card>

      <el-card class="trace-search trace-search-recall">
        <template #header>
          <div class="card-title-row">
            <span><span class="trace-icon">↺</span> 批次召回</span>
            <el-tag size="small" effect="plain" type="danger">按料盘批次</el-tag>
          </div>
        </template>
        <div class="trace-actions">
          <el-select v-model="selectedBatch" filterable placeholder="选择物料批次" style="width: 260px">
            <el-option v-for="b in batches" :key="b.batchNo" :label="b.batchNo + ' · ' + b.materialName" :value="b.batchNo" />
          </el-select>
          <el-button type="danger" plain @click="loadRecall" :loading="loadingRecall">反查受影响板</el-button>
          <span class="muted">给定料盘/锡膏批次，查出所有使用过它的 PCBA</span>
        </div>
      </el-card>
    </div>

    <el-card v-if="trace && !trace.found" style="margin-top:14px">
      <el-alert :title="trace.message || '未找到该板码'" type="warning" show-icon :closable="false" />
    </el-card>

    <template v-if="trace && trace.found">
      <el-card class="trace-result" style="margin-top:14px">
        <template #header>
          <div class="card-title-row">
            <span>单板追溯结果 · {{ trace.board.boardSn }}</span>
            <el-tag :type="boardStatusType(trace.board.status)" effect="light">{{ trace.board.status }}</el-tag>
          </div>
        </template>
        <div class="trace-chips">
          <div class="trace-chip"><span>物料批次</span><b>{{ trace.materials.length }}</b></div>
          <div class="trace-chip"><span>检验记录</span><b>{{ trace.inspections.length }}</b></div>
          <div class="trace-chip"><span>追溯事件</span><b>{{ trace.events.length }}</b></div>
          <div class="trace-chip"><span>缺陷 / 返修</span><b>{{ trace.defects.length }}</b></div>
        </div>
        <el-descriptions :column="4" border size="small">
          <el-descriptions-item label="产品">{{ trace.board.productName }}</el-descriptions-item>
          <el-descriptions-item label="工单 ID">{{ trace.board.workOrderId }}</el-descriptions-item>
          <el-descriptions-item label="FPY">{{ trace.board.fpy }}%</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ trace.board.createdAt }}</el-descriptions-item>
        </el-descriptions>

        <div class="two-col" style="margin-top:14px">
          <div>
            <h4>物料 / 料盘批次</h4>
            <el-table :data="trace.materials" size="small" border stripe>
              <el-table-column prop="position" label="位号" width="70" />
              <el-table-column prop="materialName" label="物料" min-width="140" />
              <el-table-column prop="batchNo" label="批次" min-width="150" />
            </el-table>
          </div>
          <div>
            <h4>检验记录</h4>
            <el-table :data="trace.inspections" size="small" border stripe>
              <el-table-column prop="inspectionType" label="类型" width="70" />
              <el-table-column prop="result" label="结果" width="70">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.result === '合格' ? 'success' : 'danger'">{{ row.result }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="defectType" label="缺陷" width="80" />
              <el-table-column prop="measuredValue" label="测量/描述" min-width="150" />
              <el-table-column prop="inspector" label="检验员" width="80" />
            </el-table>
          </div>
        </div>

        <h4 style="margin-top:16px">追溯时间线</h4>
        <el-timeline>
          <el-timeline-item
            v-for="e in trace.events"
            :key="e.id"
            :timestamp="e.eventTime"
            :type="e.result === '合格' ? 'success' : e.result === '不合格' ? 'danger' : 'primary'"
          >
            <div style="font-weight:700">{{ e.eventName }} <el-tag size="small" effect="plain">{{ e.eventType }}</el-tag></div>
            <div class="muted">设备：{{ e.equipmentCode || '-' }} · 人员：{{ e.operator || '-' }} · 批次：{{ e.materialBatch || '-' }}</div>
            <div style="margin-top:3px">{{ e.parameter }} <span class="muted">→ {{ e.result }}</span></div>
          </el-timeline-item>
        </el-timeline>
      </el-card>

      <el-card v-if="trace.defects.length" class="trace-result" style="margin-top:14px">
        <template #header>
          <div class="card-title-row">
            <span>缺陷 / 返修记录</span>
            <el-tag size="small" type="warning" effect="plain">{{ trace.defects.length }} 条</el-tag>
          </div>
        </template>
        <el-table :data="trace.defects" size="small" border stripe>
          <el-table-column prop="defectType" label="缺陷" width="80" />
          <el-table-column prop="severity" label="等级" width="70" />
          <el-table-column prop="position" label="位置" width="70" />
          <el-table-column prop="description" label="描述" min-width="220" />
          <el-table-column label="照片" width="70">
            <template #default="{ row }">
              <el-image v-if="row.photoUrl" :src="row.photoUrl" :preview-src-list="[row.photoUrl]" preview-teleported fit="cover"
                        style="width:44px;height:44px;border-radius:6px" />
              <span v-else class="muted">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="defectStatusType(row.status)" effect="light">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="reportTime" label="上报时间" width="160" />
        </el-table>
      </el-card>
    </template>

    <el-card v-if="recall" class="trace-result trace-recall" style="margin-top:14px">
      <template #header>
        <div class="card-title-row">
          <span>批次召回结果 · {{ recall.batch }}</span>
          <div style="display:flex;gap:8px;align-items:center">
            <el-tag type="danger" effect="dark">受影响 {{ recall.count }} 块板</el-tag>
            <el-button size="small" type="success" plain @click="exportRecall">导出 CSV</el-button>
          </div>
        </div>
      </template>
      <div class="trace-chips">
        <div class="trace-chip"><span>受影响板</span><b>{{ recall.count }}</b></div>
        <div class="trace-chip"><span>关联缺陷</span><b>{{ (recall.defects || []).length }}</b></div>
        <div class="trace-chip"><span>物料</span><b>{{ recall.batchInfo?.materialName || recall.batch || '-' }}</b></div>
      </div>
      <el-descriptions v-if="recall.batchInfo" :column="4" border size="small" style="margin-bottom:12px">
        <el-descriptions-item label="物料">{{ recall.batchInfo.materialName }}</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ recall.batchInfo.supplier }}</el-descriptions-item>
        <el-descriptions-item label="批次">{{ recall.batchInfo.batchNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ recall.batchInfo.status }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="recall.boards" size="small" border stripe max-height="260">
        <el-table-column prop="boardSn" label="板码" min-width="160" />
        <el-table-column prop="productName" label="产品" min-width="160" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="boardStatusType(row.status)" effect="light">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fpy" label="FPY" width="80" />
        <el-table-column prop="createdAt" label="创建时间" width="160" />
      </el-table>
      <div v-if="recall.defects?.length" style="margin-top:12px">
        <h4>该批次关联缺陷</h4>
        <el-table :data="recall.defects" size="small" border stripe>
          <el-table-column prop="boardSn" label="板码" min-width="160" />
          <el-table-column prop="defectType" label="缺陷" width="80" />
          <el-table-column label="照片" width="70">
            <template #default="{ row }">
              <el-image v-if="row.photoUrl" :src="row.photoUrl" :preview-src-list="[row.photoUrl]" preview-teleported fit="cover"
                        style="width:44px;height:44px;border-radius:6px" />
              <span v-else class="muted">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="defectStatusType(row.status)" effect="light">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import api, { getBoards, getBatches, getRecall, getTrace, subscribeUpdates } from '../api'
import PageHeader from './PageHeader.vue'

const boards = ref([])
const batches = ref([])
const selectedSn = ref('SN-20261226-0003')
const selectedBatch = ref('RL-20261218-02')
const trace = ref(null)
const recall = ref(null)
const loadingTrace = ref(false)
const loadingRecall = ref(false)
let offUpdates = null

async function loadTrace() {
  if (!selectedSn.value) return
  loadingTrace.value = true
  try {
    const { data } = await getTrace(selectedSn.value)
    trace.value = data
  } finally {
    loadingTrace.value = false
  }
}

async function loadRecall() {
  if (!selectedBatch.value) return
  loadingRecall.value = true
  try {
    const { data } = await getRecall(selectedBatch.value)
    recall.value = data
  } finally {
    loadingRecall.value = false
  }
}

async function exportRecall() {
  if (!selectedBatch.value) return
  const res = await api.get('/trace/recall/export', {
    params: { batch: selectedBatch.value },
    responseType: 'blob'
  })
  const url = URL.createObjectURL(res.data)
  const link = document.createElement('a')
  link.href = url
  link.download = `recall-${selectedBatch.value}.csv`
  link.click()
  URL.revokeObjectURL(url)
}

function boardStatusType(s) {
  if (s === '良品' || s === '已返修' || s === '已关闭') return 'success'
  if (s === '返修中' || s === '待复检') return 'warning'
  if (s === '待处理' || s === '报废' || s === '已报废') return 'danger'
  return 'info'
}

function defectStatusType(s) {
  if (s === '待处理') return 'danger'
  if (s === '返修中') return 'warning'
  if (s === '已返修' || s === '已关闭') return 'success'
  if (s === '已报废') return 'danger'
  return 'info'
}

async function init() {
  const [b, m] = await Promise.all([getBoards(), getBatches()])
  boards.value = b.data
  batches.value = m.data
  await loadTrace()
}

onMounted(() => {
  init()
  offUpdates = subscribeUpdates(async () => {
    const { data } = await getBoards()
    boards.value = data
    loadTrace()
    if (recall.value) loadRecall()
  })
})

onBeforeUnmount(() => {
  if (offUpdates) offUpdates()
})
</script>

<style scoped>
.trace-search {
  border-top: 3px solid #2a9383;
}

.trace-search-recall {
  border-top-color: #ef4444;
}

.trace-icon {
  display: inline-grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: 7px;
  margin-right: 6px;
  background: #eef6f2;
  color: #0b6b5d;
  font-weight: 700;
  border: 1px solid #dff3ee;
}

.trace-search-recall .trace-icon {
  background: #fef2f2;
  color: #dc2626;
  border-color: #fecaca;
}

.trace-result {
  border-top: 3px solid #bfeee3;
}

.trace-recall {
  border-top-color: #fecaca;
}

.trace-chips {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 10px;
  margin-bottom: 14px;
}

.trace-chip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f8f5ef;
  border: 1px solid #efeae0;
}

.trace-chip span {
  color: #8c877c;
  font-size: 12px;
}

.trace-chip b {
  color: #0b0c0e;
  font-size: 14px;
}
</style>

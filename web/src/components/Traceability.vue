<template>
  <div class="page">
    <h2 class="page-title">质量追溯</h2>

    <div class="two-col">
      <el-card>
        <template #header>单板追溯</template>
        <div class="trace-actions">
          <el-select v-model="selectedSn" filterable placeholder="选择板码" style="width: 260px">
            <el-option v-for="b in boards" :key="b.boardSn" :label="b.boardSn + ' · ' + b.status" :value="b.boardSn" />
          </el-select>
          <el-button type="primary" @click="loadTrace" :loading="loadingTrace">追溯</el-button>
          <span class="muted">按单件码查全部料盘、工序、设备、人员、检验和返修记录</span>
        </div>
      </el-card>

      <el-card>
        <template #header>批次召回</template>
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
      <el-card style="margin-top:14px">
        <template #header>
          <div style="display:flex;justify-content:space-between;align-items:center">
            <span>单板追溯结果 · {{ trace.board.boardSn }}</span>
            <el-tag :type="trace.board.status === '良品' ? 'success' : trace.board.status === '返修中' ? 'warning' : 'danger'">{{ trace.board.status }}</el-tag>
          </div>
        </template>
        <el-descriptions :column="4" border size="small">
          <el-descriptions-item label="产品">{{ trace.board.productName }}</el-descriptions-item>
          <el-descriptions-item label="工单 ID">{{ trace.board.workOrderId }}</el-descriptions-item>
          <el-descriptions-item label="FPY">{{ trace.board.fpy }}%</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ trace.board.createdAt }}</el-descriptions-item>
        </el-descriptions>

        <div class="two-col" style="margin-top:14px">
          <div>
            <h4>物料 / 料盘批次</h4>
            <el-table :data="trace.materials" size="small" border>
              <el-table-column prop="position" label="位号" width="70" />
              <el-table-column prop="materialName" label="物料" min-width="140" />
              <el-table-column prop="batchNo" label="批次" min-width="150" />
            </el-table>
          </div>
          <div>
            <h4>检验记录</h4>
            <el-table :data="trace.inspections" size="small" border>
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

      <el-card v-if="trace.defects.length" style="margin-top:14px">
        <template #header>缺陷 / 返修记录</template>
        <el-table :data="trace.defects" size="small" border>
          <el-table-column prop="defectType" label="缺陷" width="80" />
          <el-table-column prop="severity" label="等级" width="70" />
          <el-table-column prop="position" label="位置" width="70" />
          <el-table-column prop="description" label="描述" min-width="220" />
          <el-table-column prop="status" label="状态" width="90" />
          <el-table-column prop="reportTime" label="上报时间" width="160" />
        </el-table>
      </el-card>
    </template>

    <el-card v-if="recall" style="margin-top:14px">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center">
          <span>批次召回结果 · {{ recall.batch }}</span>
          <el-tag type="danger" effect="dark">受影响 {{ recall.count }} 块板</el-tag>
        </div>
      </template>
      <el-descriptions v-if="recall.batchInfo" :column="4" border size="small" style="margin-bottom:12px">
        <el-descriptions-item label="物料">{{ recall.batchInfo.materialName }}</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ recall.batchInfo.supplier }}</el-descriptions-item>
        <el-descriptions-item label="批次">{{ recall.batchInfo.batchNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ recall.batchInfo.status }}</el-descriptions-item>
      </el-descriptions>
      <el-table :data="recall.boards" size="small" border max-height="260">
        <el-table-column prop="boardSn" label="板码" min-width="160" />
        <el-table-column prop="productName" label="产品" min-width="160" />
        <el-table-column prop="status" label="状态" width="90" />
        <el-table-column prop="fpy" label="FPY" width="80" />
        <el-table-column prop="createdAt" label="创建时间" width="160" />
      </el-table>
      <div v-if="recall.defects?.length" style="margin-top:12px">
        <h4>该批次关联缺陷</h4>
        <el-table :data="recall.defects" size="small" border>
          <el-table-column prop="boardSn" label="板码" min-width="160" />
          <el-table-column prop="defectType" label="缺陷" width="80" />
          <el-table-column prop="status" label="状态" width="90" />
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getBoards, getBatches, getRecall, getTrace } from '../api'

const boards = ref([])
const batches = ref([])
const selectedSn = ref('SN-20261226-0003')
const selectedBatch = ref('RL-20261218-02')
const trace = ref(null)
const recall = ref(null)
const loadingTrace = ref(false)
const loadingRecall = ref(false)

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

async function init() {
  const [b, m] = await Promise.all([getBoards(), getBatches()])
  boards.value = b.data
  batches.value = m.data
  await loadTrace()
}

onMounted(init)
</script>

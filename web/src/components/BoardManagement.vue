<template>
  <div class="page">
    <PageHeader title="板码管理" subtitle="新增板码 · 自动生成 SN · 二维码标签批量打印" icon="▥">
      <el-tag size="small" effect="dark" type="success" round>二维码内容 = 板码</el-tag>
    </PageHeader>

    <div class="kpi-grid">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">板码总数</div>
        <div class="value">{{ summary.total }}<span class="unit">块</span></div>
        <div class="kpi-hint">当前全部 PCBA</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">良品</div>
        <div class="value">{{ summary.good }}<span class="unit">块</span></div>
        <div class="kpi-hint">当前可直接放行</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">已返修</div>
        <div class="value">{{ summary.reworked }}<span class="unit">块</span></div>
        <div class="kpi-hint">返修后已恢复</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">待生产 / 生产中</div>
        <div class="value">{{ summary.wip }}<span class="unit">块</span></div>
        <div class="kpi-hint">单板扫码工单在制板</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-slate">
        <div class="label">待处理 / 返修中</div>
        <div class="value">{{ summary.issue }}<span class="unit">块</span></div>
        <div class="kpi-hint">需要继续跟进的板</div>
      </div>
    </div>

    <el-card>
      <template #header>
        <div class="card-title-row">
          <span>板码列表</span>
          <div class="board-actions">
            <span class="muted">共 {{ filteredBoards.length }} 条 · 已选 {{ selectedRows.length }} 条</span>
            <el-button
              type="primary"
              size="small"
              :disabled="!selectedRows.length"
              @click="printBoards(selectedRows)"
            >
              生成二维码打印页（{{ selectedRows.length }}）
            </el-button>
            <el-button type="success" size="small" @click="openCreate">新增板码</el-button>
          </div>
        </div>
      </template>

      <div class="board-toolbar">
        <el-input
          v-model="search"
          clearable
          placeholder="搜索板码 / 产品 / 工单"
          style="width: 300px"
        >
          <template #prefix>⌕</template>
        </el-input>
        <el-select v-model="statusFilter" style="width: 160px">
          <el-option label="全部状态" value="全部" />
          <el-option label="待生产" value="待生产" />
          <el-option label="生产中" value="生产中" />
          <el-option label="良品" value="良品" />
          <el-option label="已返修" value="已返修" />
          <el-option label="待处理" value="待处理" />
          <el-option label="返修中" value="返修中" />
          <el-option label="报废" value="报废" />
        </el-select>
        <span class="muted">勾选板码后可批量生成二维码；二维码内容就是板码，可直接用小程序扫码追溯。</span>
      </div>

      <el-table
        ref="tableRef"
        v-loading="loading"
        :data="filteredBoards"
        size="small"
        stripe
        row-key="boardSn"
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="46" />
        <el-table-column prop="boardSn" label="板码" min-width="170">
          <template #default="{ row }">
            <span class="board-sn">{{ row.boardSn }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="productName" label="产品" min-width="180" />
        <el-table-column label="工单" min-width="165">
          <template #default="{ row }">
            <span class="board-order">{{ row.orderNo || row.workOrderId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)" effect="light" disable-transitions>{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="FPY" width="90">
          <template #default="{ row }">
            <span v-if="Number(row.fpy) > 0">{{ row.fpy }}%</span>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="printBoards([row])">二维码</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialog" title="新增板码" width="500px" @closed="resetForm">
      <el-form label-width="90px">
        <el-form-item label="工单">
          <el-select v-model="form.workOrderId" placeholder="选择工单" style="width: 100%" filterable>
            <el-option
              v-for="o in orders"
              :key="o.id"
              :label="o.orderNo + ' · ' + o.productName"
              :value="o.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="产品">
          <span>{{ selectedOrder?.productName || '-' }}</span>
        </el-form-item>
        <el-form-item label="板码">
          <el-input
            v-model="form.boardSn"
            placeholder="留空自动生成，如 SN-20261228-0001"
            maxlength="64"
          />
        </el-form-item>
        <el-form-item label="初始状态">
          <el-tag type="success" effect="light">良品</el-tag>
          <span class="muted" style="margin-left: 10px">FPY 100 · 自动写入“建板建档”追溯事件</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitCreate">创建板码</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import QRCode from 'qrcode'
import api, { getWorkOrders, subscribeUpdates } from '../api'
import PageHeader from './PageHeader.vue'

const boards = ref([])
const orders = ref([])
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const search = ref('')
const statusFilter = ref('全部')
const selectedRows = ref([])
const tableRef = ref(null)
let offUpdates = null

const form = reactive({
  workOrderId: null,
  boardSn: ''
})

const filteredBoards = computed(() => {
  const keyword = search.value.trim().toLowerCase()
  return boards.value.filter((b) => {
    const statusMatch = statusFilter.value === '全部' || b.status === statusFilter.value
    const text = [b.boardSn, b.productName, b.orderNo, b.workOrderId]
      .filter(Boolean)
      .join(' ')
      .toLowerCase()
    return statusMatch && (!keyword || text.includes(keyword))
  })
})

const selectedOrder = computed(() => orders.value.find((o) => o.id === form.workOrderId))

const summary = computed(() => {
  const list = boards.value
  const count = (status) => list.filter((b) => b.status === status).length
  return {
    total: list.length,
    good: count('良品'),
    reworked: count('已返修'),
    wip: count('待生产') + count('生产中'),
    issue: count('待处理') + count('返修中')
  }
})

function statusType(status) {
  if (status === '良品' || status === '已返修') return 'success'
  if (status === '返修中') return 'warning'
  if (status === '待处理' || status === '报废' || status === '已报废') return 'danger'
  return 'info'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

function onSelectionChange(rows) {
  selectedRows.value = rows
}

watch([search, statusFilter], async () => {
  await nextTick()
  tableRef.value?.clearSelection()
  selectedRows.value = []
})

async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/boards')
    boards.value = data || []
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '板码列表加载失败')
  } finally {
    loading.value = false
  }
}

async function loadOrders() {
  try {
    const { data } = await getWorkOrders()
    orders.value = data || []
  } catch (e) {
    // 工单列表用于新增板码，不影响列表展示
  }
}

function resetForm() {
  form.workOrderId = null
  form.boardSn = ''
}

function openCreate() {
  resetForm()
  form.workOrderId = (orders.value.find((o) => o.status === '生产中') || orders.value[0])?.id || null
  dialog.value = true
}

async function submitCreate() {
  if (!form.workOrderId) {
    ElMessage.warning('请选择工单')
    return
  }
  saving.value = true
  try {
    const { data } = await api.post('/boards', {
      workOrderId: form.workOrderId,
      boardSn: form.boardSn.trim()
    })
    if (!data.success) {
      ElMessage.error(data.message || '创建失败')
      return
    }
    ElMessage.success(data.message || '板码已创建')
    dialog.value = false
    search.value = ''
    statusFilter.value = '全部'
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '创建失败')
  } finally {
    saving.value = false
  }
}

function escapeHtml(value) {
  return String(value ?? '').replace(/[&<>"']/g, (c) => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;'
  }[c]))
}

function buildPrintHtml(items) {
  const cards = items.map((item) => `
    <div class="qr-card">
      <img src="${item.qr}" alt="板码二维码" />
      <div class="qr-sn">${escapeHtml(item.boardSn)}</div>
      <div class="qr-meta">${escapeHtml(item.productName || '')}</div>
      <div class="qr-meta">${escapeHtml(item.orderNo || '')}</div>
    </div>
  `).join('')
  return `<!doctype html>
  <html lang="zh-CN">
  <head>
    <meta charset="utf-8" />
    <title>SMT MES 板码二维码打印</title>
    <style>
      @page { size: A4; margin: 12mm; }
      * { box-sizing: border-box; }
      body { margin: 0; padding: 22px 26px; font-family: "Microsoft YaHei", Arial, sans-serif; color: #0f172a; }
      .print-toolbar { display: flex; align-items: center; gap: 14px; margin-bottom: 18px; }
      .print-toolbar h1 { font-size: 20px; margin: 0 auto 0 0; }
      .print-btn { border: 0; border-radius: 8px; background: #0f766e; color: #fff; padding: 10px 18px; font-size: 14px; cursor: pointer; }
      .close-btn { border: 1px solid #cbd5e1; border-radius: 8px; background: #fff; color: #334155; padding: 9px 16px; font-size: 14px; cursor: pointer; }
      .qr-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
      .qr-card { border: 1px dashed #cbd5e1; border-radius: 10px; padding: 12px 10px 10px; text-align: center; break-inside: avoid; }
      .qr-card img { width: 100%; max-width: 170px; height: auto; image-rendering: pixelated; }
      .qr-sn { font-family: Consolas, "Courier New", monospace; font-size: 13px; font-weight: 700; margin-top: 8px; }
      .qr-meta { color: #64748b; font-size: 11px; margin-top: 3px; line-height: 1.4; }
      .qr-note { color: #94a3b8; font-size: 11px; margin-bottom: 14px; }
      @media print {
        body { padding: 0; }
        .print-toolbar { display: none; }
        .qr-grid { gap: 10px; }
        .qr-card { border-color: #94a3b8; }
      }
    </style>
  </head>
  <body>
    <div class="print-toolbar">
      <h1>SMT MES 板码二维码</h1>
      <button class="print-btn" onclick="window.print()">打印 / 另存为 PDF</button>
      <button class="close-btn" onclick="window.close()">关闭</button>
    </div>
    <div class="qr-note">共 ${items.length} 块板 · 二维码内容就是板码，用微信小程序“扫一扫 / 输入板码追溯”即可扫码。</div>
    <div class="qr-grid">${cards}</div>
  </body>
  </html>`
}

async function printBoards(list) {
  if (!list || !list.length) {
    ElMessage.warning('请先勾选要打印的板码')
    return
  }
  const printWindow = window.open('', '_blank')
  if (!printWindow) {
    ElMessage.warning('浏览器拦截了打印窗口，请允许本站弹出窗口后重试')
    return
  }
  printWindow.document.write('<html><head><title>正在生成二维码...</title></head><body style="font-family:sans-serif;padding:24px">正在生成二维码...</body></html>')
  printWindow.document.close()
  try {
    const items = await Promise.all(list.map(async (b) => ({
      boardSn: b.boardSn,
      productName: b.productName,
      orderNo: b.orderNo || b.workOrderId,
      qr: await QRCode.toDataURL(b.boardSn, {
        width: 256,
        margin: 2,
        errorCorrectionLevel: 'M'
      })
    })))
    printWindow.document.open()
    printWindow.document.write(buildPrintHtml(items))
    printWindow.document.close()
    printWindow.focus()
  } catch (e) {
    printWindow.document.body.innerText = '二维码生成失败，请刷新后重试'
  }
}

onMounted(async () => {
  await Promise.all([load(), loadOrders()])
  offUpdates = subscribeUpdates(() => load())
})

onBeforeUnmount(() => {
  if (offUpdates) offUpdates()
})
</script>

<style scoped>
.board-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.board-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.board-sn {
  font-family: Consolas, "Cascadia Code", monospace;
  font-weight: 700;
  color: #0f172a;
}

.board-order {
  color: #334155;
  font-family: Consolas, "Cascadia Code", monospace;
  font-size: 12px;
}
</style>

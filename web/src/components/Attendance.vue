<template>
  <div class="page">
    <PageHeader title="考勤打卡" subtitle="班次自动带出 · 上下班打卡 · 工时自动累计到绩效" icon="◷">
      <el-tag size="small" effect="dark" :type="statusType" round>{{ statusText }}</el-tag>
    </PageHeader>

    <div class="kpi-grid attendance-kpis">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">今日工时</div>
        <div class="value">{{ hours(me.todayHours) }}<span class="unit">h</span></div>
        <div class="kpi-hint">已下班打卡累计</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">当前状态</div>
        <div class="value attendance-state">{{ statusText }}</div>
        <div class="kpi-hint">{{ me.open ? '已上班打卡' : (me.sessions.length ? '今日已下班' : '今日还未打卡') }}</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">当前班次</div>
        <div class="value attendance-state">{{ me.shift || '—' }}</div>
        <div class="kpi-hint">取自员工档案</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">今日打卡</div>
        <div class="value">{{ me.sessions.length }}<span class="unit">次</span></div>
        <div class="kpi-hint">上下班配对记录</div>
      </div>
    </div>

    <el-card class="attendance-card">
      <template #header>
        <div class="card-title-row">
          <span>我的今日考勤</span>
          <span class="muted">单次打卡区间最多按 16h 计入，下班后自动写入今日绩效</span>
        </div>
      </template>

      <el-alert
        v-if="!me.bound"
        type="warning"
        :closable="false"
        show-icon
        title="当前账号未绑定员工工号，无法打卡"
        description="管理员账号不参与员工打卡；请使用已绑定工号的操作工或质量账号。"
      />

      <template v-else>
        <div class="attendance-main">
          <div class="attendance-person">
            <div class="attendance-avatar">{{ (me.workerName || '?').slice(0, 1) }}</div>
            <div>
              <div class="attendance-name">{{ me.workerName }}</div>
              <div class="attendance-meta">{{ me.workerNo }} · {{ me.shift || '未配置班次' }}</div>
            </div>
          </div>
          <div class="attendance-actions">
            <div v-if="me.open" class="attendance-open">
              上班时间：{{ formatTime(me.open.clockIn) }}
            </div>
            <el-button
              v-if="me.open"
              type="danger"
              :loading="busy"
              @click="clockOut"
            >下班打卡</el-button>
            <el-button
              v-else
              type="primary"
              :loading="busy"
              @click="clockIn"
            >上班打卡</el-button>
          </div>
        </div>

        <div v-if="me.open" class="attendance-open-note">
          已开始上班，当前班次 {{ me.shift || me.open.shift }}。下班打卡后本次工时将自动累计到今日绩效。
        </div>

        <el-table v-if="me.sessions.length" :data="me.sessions" size="small" border stripe class="attendance-table">
          <el-table-column label="上班打卡" min-width="170">
            <template #default="{ row }">{{ formatTime(row.clockIn) }}</template>
          </el-table-column>
          <el-table-column label="下班打卡" min-width="170">
            <template #default="{ row }">{{ row.clockOut ? formatTime(row.clockOut) : '进行中' }}</template>
          </el-table-column>
          <el-table-column prop="shift" label="班次" width="90" />
          <el-table-column label="工时" width="100" align="right">
            <template #default="{ row }">{{ row.status === 'OPEN' ? '—' : hours(row.workHours) + ' h' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === 'OPEN' ? 'success' : 'info'" effect="light">
                {{ row.status === 'OPEN' ? '已上班' : '已下班' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
        <div v-else class="attendance-empty muted">今日还没有打卡记录。</div>
      </template>
    </el-card>

    <el-card v-if="canSeeAll" class="attendance-card">
      <template #header>
        <div class="card-title-row">
          <span>全员最近打卡</span>
          <span class="muted">最近 100 条 · 管理员/质量可见</span>
        </div>
      </template>
      <el-table v-if="records.length" :data="records" size="small" border stripe>
        <el-table-column prop="workerName" label="员工" width="110" />
        <el-table-column prop="workerNo" label="工号" width="90" />
        <el-table-column prop="workDate" label="日期" width="110" />
        <el-table-column prop="shift" label="班次" width="80" />
        <el-table-column label="上班" min-width="160">
          <template #default="{ row }">{{ formatTime(row.clockIn) }}</template>
        </el-table-column>
        <el-table-column label="下班" min-width="160">
          <template #default="{ row }">{{ row.clockOut ? formatTime(row.clockOut) : '进行中' }}</template>
        </el-table-column>
        <el-table-column label="工时" width="90" align="right">
          <template #default="{ row }">{{ row.status === 'OPEN' ? '—' : hours(row.workHours) + ' h' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === 'OPEN' ? 'success' : 'info'" effect="light">
              {{ row.status === 'OPEN' ? '已上班' : '已下班' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div v-else class="attendance-empty muted">还没有任何考勤记录。</div>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api, { subscribeUpdates } from '../api'
import { authState } from '../auth'
import PageHeader from './PageHeader.vue'

const me = ref({
  bound: false,
  workerNo: '',
  workerName: '',
  shift: '',
  open: null,
  sessions: [],
  todayHours: 0
})
const records = ref([])
const busy = ref(false)
let offUpdates = null

const canSeeAll = computed(() => ['ADMIN', 'QUALITY'].includes(authState.user?.role))

const statusText = computed(() => {
  if (!me.value.bound) return '未绑定'
  if (me.value.open) return '已上班'
  if (me.value.sessions.length) return '已下班'
  return '未打卡'
})

const statusType = computed(() => {
  if (!me.value.bound) return 'warning'
  if (me.value.open) return 'success'
  if (me.value.sessions.length) return 'info'
  return 'info'
})

function hours(value) {
  const number = Number(value || 0)
  return Number.isFinite(number) ? number.toFixed(2) : '0.00'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

async function load() {
  const { data } = await api.get('/attendance/me')
  me.value = {
    bound: Boolean(data.bound),
    workerNo: data.workerNo || '',
    workerName: data.workerName || '',
    shift: data.shift || '',
    open: data.open || null,
    sessions: data.sessions || [],
    todayHours: data.todayHours || 0
  }
  if (canSeeAll.value) {
    const { data: all } = await api.get('/attendance/records')
    records.value = all || []
  } else {
    records.value = []
  }
}

async function clockIn() {
  busy.value = true
  try {
    const { data } = await api.post('/attendance/clock-in')
    if (!data.success) {
      ElMessage.error(data.message || '上班打卡失败')
      return
    }
    ElMessage.success(data.message || '上班打卡成功')
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '上班打卡失败')
  } finally {
    busy.value = false
  }
}

async function clockOut() {
  busy.value = true
  try {
    const { data } = await api.post('/attendance/clock-out')
    if (!data.success) {
      ElMessage.error(data.message || '下班打卡失败')
      return
    }
    ElMessage.success(data.message || '下班打卡成功')
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '下班打卡失败')
  } finally {
    busy.value = false
  }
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
.attendance-state {
  font-size: 22px !important;
}

.attendance-card {
  margin-bottom: 16px;
}

.attendance-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 16px;
  border-radius: 14px;
  background: linear-gradient(135deg, #f0fdfa, #f8fafc);
  border: 1px solid #ccfbf1;
}

.attendance-person {
  display: flex;
  align-items: center;
  gap: 12px;
}

.attendance-avatar {
  width: 46px;
  height: 46px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  font-weight: 700;
  background: linear-gradient(135deg, #0f766e, #14b8a6);
  box-shadow: 0 8px 18px rgba(13, 148, 136, 0.22);
}

.attendance-name {
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
}

.attendance-meta {
  margin-top: 3px;
  color: #64748b;
  font-size: 12px;
}

.attendance-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.attendance-open {
  color: #0f766e;
  font-weight: 600;
  font-size: 13px;
}

.attendance-open-note {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  color: #0f766e;
  background: #f0fdfa;
  border: 1px solid #99f6e4;
  font-size: 12px;
}

.attendance-table {
  margin-top: 16px;
}

.attendance-empty {
  padding: 22px 0 8px;
  text-align: center;
  font-size: 13px;
}

.attendance-kpis {
  margin-bottom: 16px;
}
</style>

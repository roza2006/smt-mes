<template>
  <div class="page">
    <PageHeader title="用户管理" subtitle="账号 · 角色 · 员工工号绑定 · 演示数据重置" icon="◉">
      <el-tag size="small" effect="dark" type="success" round>仅管理员</el-tag>
    </PageHeader>

    <div class="kpi-grid">
      <div class="kpi-card kpi-accent kpi-accent-blue">
        <div class="label">用户总数</div>
        <div class="value">{{ users.length }}<span class="unit">人</span></div>
        <div class="kpi-hint">含启用 / 停用账号</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-teal">
        <div class="label">管理员</div>
        <div class="value">{{ counts.ADMIN }}<span class="unit">人</span></div>
        <div class="kpi-hint">可查看用户管理</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-amber">
        <div class="label">质量</div>
        <div class="value">{{ counts.QUALITY }}<span class="unit">人</span></div>
        <div class="kpi-hint">质量分析与追溯</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-slate">
        <div class="label">操作工</div>
        <div class="value">{{ counts.OPERATOR }}<span class="unit">人</span></div>
        <div class="kpi-hint">现场报工与防错</div>
      </div>
      <div class="kpi-card kpi-accent kpi-accent-violet">
        <div class="label">已绑定工号</div>
        <div class="value">{{ boundCount }}<span class="unit">人</span></div>
        <div class="kpi-hint">可用于小程序员工登录</div>
      </div>
    </div>

    <el-card>
      <template #header>
        <div class="card-title-row">
          <span>账号列表</span>
          <div class="user-actions">
            <span class="muted">共 {{ users.length }} 个账号</span>
            <el-button type="primary" size="small" @click="openCreate">新增用户</el-button>
          </div>
        </div>
      </template>
      <el-table :data="users" size="small" stripe v-loading="loading">
        <el-table-column prop="username" label="账号" width="120" />
        <el-table-column prop="displayName" label="显示名称" min-width="120" />
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="roleType(row.role)" effect="light" disable-transitions>{{ roleLabel(row.role) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="绑定工号" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.workerNo" size="small" effect="plain" disable-transitions>{{ row.workerNo }}</el-tag>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.enabled ? 'success' : 'info'" effect="light" disable-transitions>{{ row.enabled ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card class="reset-card">
      <template #header>
        <div class="card-title-row">
          <span>演示数据</span>
          <el-tag size="small" effect="plain" type="warning">谨慎操作</el-tag>
        </div>
      </template>
      <div class="reset-row">
        <div>
          <div class="reset-title">重置演示数据</div>
          <div class="muted">
            清空工单、板码、缺陷、返修、绩效等业务数据并重新灌入演示数据；
            登录账号、密码和员工绑定会保留。
          </div>
        </div>
        <el-button type="danger" plain :loading="resetting" @click="resetDemo">重置演示数据</el-button>
      </div>
    </el-card>

    <el-dialog v-model="dialog" :title="editingId ? '编辑用户' : '新增用户'" width="480px" @closed="resetForm">
      <el-form label-width="90px">
        <el-form-item label="账号">
          <el-input v-model="form.username" :disabled="Boolean(editingId)" placeholder="如 W006、质量员01" />
        </el-form-item>
        <el-form-item label="显示名称">
          <el-input v-model="form.displayName" placeholder="员工姓名或岗位名" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.role" style="width:100%">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="质量" value="QUALITY" />
            <el-option label="操作工" value="OPERATOR" />
          </el-select>
        </el-form-item>
        <el-form-item label="绑定工号">
          <el-input v-model="form.workerNo" placeholder="对应 worker 表工号，可留空" />
        </el-form-item>
        <el-form-item :label="editingId ? '新密码' : '密码'">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :placeholder="editingId ? '留空则不修改密码' : '至少 6 位'"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enabled" active-text="启用" inactive-text="停用" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'
import { roleLabel } from '../auth'
import PageHeader from './PageHeader.vue'

const users = ref([])
const loading = ref(false)
const saving = ref(false)
const resetting = ref(false)
const dialog = ref(false)
const editingId = ref(null)

const form = reactive({
  username: '',
  displayName: '',
  role: 'OPERATOR',
  workerNo: '',
  password: '',
  enabled: true
})

const counts = computed(() => {
  const base = { ADMIN: 0, QUALITY: 0, OPERATOR: 0 }
  for (const u of users.value) {
    if (base[u.role] !== undefined) base[u.role] += 1
  }
  return base
})

const boundCount = computed(() => users.value.filter(u => u.workerNo).length)

function roleType(role) {
  if (role === 'ADMIN') return 'danger'
  if (role === 'QUALITY') return 'warning'
  return 'success'
}

function formatTime(value) {
  if (!value) return '-'
  return String(value).replace('T', ' ').slice(0, 19)
}

function resetForm() {
  editingId.value = null
  form.username = ''
  form.displayName = ''
  form.role = 'OPERATOR'
  form.workerNo = ''
  form.password = ''
  form.enabled = true
}

function openCreate() {
  resetForm()
  dialog.value = true
}

function openEdit(row) {
  editingId.value = row.id
  form.username = row.username || ''
  form.displayName = row.displayName || ''
  form.role = row.role || 'OPERATOR'
  form.workerNo = row.workerNo || ''
  form.password = ''
  form.enabled = Boolean(row.enabled)
  dialog.value = true
}

async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/users')
    users.value = data || []
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '用户列表加载失败')
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!editingId.value && !form.username.trim()) {
    ElMessage.warning('请输入账号')
    return
  }
  if (!editingId.value && (!form.password || form.password.length < 6)) {
    ElMessage.warning('密码至少 6 位')
    return
  }
  if (editingId.value && form.password && form.password.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  saving.value = true
  try {
    let result
    if (editingId.value) {
      const { data } = await api.put(`/users/${editingId.value}`, {
        displayName: form.displayName,
        role: form.role,
        workerNo: form.workerNo,
        enabled: form.enabled
      })
      result = data
      if (result.success && form.password) {
        const res = await api.post(`/users/${editingId.value}/password`, { password: form.password })
        result = res.data
      }
    } else {
      const { data } = await api.post('/users', {
        username: form.username,
        displayName: form.displayName,
        role: form.role,
        workerNo: form.workerNo,
        password: form.password,
        enabled: form.enabled
      })
      result = data
    }
    if (!result.success) {
      ElMessage.error(result.message || '保存失败')
      return
    }
    ElMessage.success(result.message || '保存成功')
    dialog.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function resetDemo() {
  try {
    await ElMessageBox.confirm(
      '将清空工单、板码、缺陷、返修、绩效等演示数据并重新灌入初始演示数据，登录账号会保留。确定继续吗？',
      '重置演示数据',
      { type: 'warning', confirmButtonText: '确定重置', cancelButtonText: '取消' }
    )
  } catch (e) {
    return
  }
  resetting.value = true
  try {
    const { data } = await api.post('/admin/reset-demo')
    if (data.success) {
      ElMessage.success(data.message || '演示数据已重置')
    } else {
      ElMessage.error(data.message || '重置失败')
    }
  } catch (e) {
    ElMessage.error(e.response?.data?.message || '重置失败')
  } finally {
    resetting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.user-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.reset-card {
  margin-top: 14px;
}

.reset-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.reset-title {
  color: #0b0c0e;
  font-weight: 700;
  font-size: 14px;
  margin-bottom: 6px;
}
</style>

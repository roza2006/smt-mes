<template>
  <div class="page">
    <h2 class="page-title">基础数据</h2>
    <el-card>
      <el-tabs v-model="active">
        <el-tab-pane label="设备" name="equipment">
          <el-table :data="equipment" size="small" border>
            <el-table-column prop="code" label="设备编码" width="140" />
            <el-table-column prop="name" label="名称" min-width="140" />
            <el-table-column prop="type" label="类型" width="80" />
            <el-table-column prop="status" label="状态" width="100" />
            <el-table-column prop="currentWorkOrder" label="当前工单" width="170" />
            <el-table-column prop="progress" label="进度" width="80" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="物料批次" name="materials">
          <el-table :data="materials" size="small" border>
            <el-table-column prop="batchNo" label="批次" width="160" />
            <el-table-column prop="materialCode" label="物料编码" width="140" />
            <el-table-column prop="materialName" label="名称" min-width="160" />
            <el-table-column prop="supplier" label="供应商" width="110" />
            <el-table-column prop="qty" label="数量" width="90" />
            <el-table-column prop="status" label="状态" width="90" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="上料记录" name="setups">
          <el-table :data="setups" size="small" border>
            <el-table-column prop="workOrderId" label="工单ID" width="80" />
            <el-table-column prop="equipmentCode" label="设备" width="140" />
            <el-table-column prop="slotNo" label="Slot" width="70" />
            <el-table-column prop="batchNo" label="料盘批次" width="160" />
            <el-table-column prop="materialName" label="物料" min-width="160" />
            <el-table-column prop="checkResult" label="核对" width="70" />
            <el-table-column prop="operator" label="操作员" width="80" />
            <el-table-column prop="setupTime" label="时间" width="160" />
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="人员" name="workers">
          <el-table :data="workers" size="small" border>
            <el-table-column prop="workerNo" label="工号" width="80" />
            <el-table-column prop="name" label="姓名" width="100" />
            <el-table-column prop="role" label="岗位" width="100" />
            <el-table-column prop="shift" label="班次" width="80" />
            <el-table-column prop="team" label="班组" width="100" />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getEquipment, getMaterials, getMaterialSetups, getWorkers } from '../api'

const active = ref('equipment')
const equipment = ref([])
const materials = ref([])
const setups = ref([])
const workers = ref([])

onMounted(async () => {
  const [e, m, s, w] = await Promise.all([getEquipment(), getMaterials(), getMaterialSetups(), getWorkers()])
  equipment.value = e.data
  materials.value = m.data
  setups.value = s.data
  workers.value = w.data
})
</script>

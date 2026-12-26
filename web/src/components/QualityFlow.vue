<template>
  <div class="page">
    <h2 class="page-title">防错执行</h2>
    <el-tabs v-model="tab">
      <el-tab-pane label="上料防错" name="material">
        <div class="two-col">
          <el-card>
            <template #header>上料核对</template>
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
                <el-input v-model="operator" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="checkMaterial">上料核对</el-button>
              </el-form-item>
            </el-form>
            <el-alert v-if="materialResult" :title="materialResult.message" :type="materialResult.passed ? 'success' : 'error'" show-icon :closable="false" />
          </el-card>

          <el-card>
            <template #header>最近上料记录</template>
            <el-table :data="materialSetups.slice(0, 8)" size="small" border>
              <el-table-column prop="equipmentCode" label="设备" width="110" />
              <el-table-column prop="slotNo" label="Slot" width="60" />
              <el-table-column prop="batchNo" label="批次" min-width="140" />
              <el-table-column prop="checkResult" label="结果" width="70">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.checkResult === '通过' ? 'success' : 'danger'">{{ row.checkResult }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="operator" label="操作员" width="80" />
              <el-table-column prop="setupTime" label="时间" width="155" />
            </el-table>
          </el-card>
        </div>
      </el-tab-pane>

      <el-tab-pane label="首件检验" name="first">
        <div class="two-col">
          <el-card>
            <template #header>首件检验</template>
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
                <el-input v-model="firstInspector" />
              </el-form-item>
              <el-form-item label="备注">
                <el-input v-model="firstRemark" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="submitFirst">提交首件检验</el-button>
              </el-form-item>
            </el-form>
            <el-alert v-if="firstResultMessage" :title="firstResultMessage" :type="firstResultMessage.includes('通过') ? 'success' : 'error'" show-icon :closable="false" />
          </el-card>

          <el-card>
            <template #header>首件记录</template>
            <el-table :data="firstArticles" size="small" border>
              <el-table-column prop="boardSn" label="板码" min-width="150" />
              <el-table-column prop="equipmentCode" label="设备" width="110" />
              <el-table-column prop="result" label="结果" width="70">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.result === '合格' ? 'success' : 'danger'">{{ row.result }}</el-tag>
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
import { computed, onMounted, ref } from 'vue'
import axios from '../api'

const tab = ref('material')
const workOrders = ref([])
const selectedOrderId = ref(1)
const bomItems = ref([])
const materialSetups = ref([])
const firstArticles = ref([])
const equipmentCode = ref('')
const slotNo = ref('')
const actualBatch = ref('')
const operator = ref('张三')
const materialResult = ref(null)
const firstBoardSn = ref('SN-20261226-0001')
const firstEquipment = ref('EQ-AOI-01')
const firstResult = ref('合格')
const firstInspector = ref('质检员A')
const firstRemark = ref('首件检验通过')
const firstResultMessage = ref('')

const equipmentOptions = computed(() => [...new Set(bomItems.value.map(x => x.equipmentCode))])
const slotOptions = computed(() => bomItems.value.filter(x => x.equipmentCode === equipmentCode.value).map(x => x.slotNo))
const currentBom = computed(() => bomItems.value.find(x => x.equipmentCode === equipmentCode.value && x.slotNo === slotNo.value))
const expectedBatch = computed(() => currentBom.value?.expectedBatchNo || '')
const expectedMaterial = computed(() => currentBom.value?.materialName || '')

function onEquipmentChange() {
  slotNo.value = ''
  const first = bomItems.value.find(x => x.equipmentCode === equipmentCode.value)
  if (first) {
    slotNo.value = first.slotNo
    actualBatch.value = first.expectedBatchNo
  }
}

async function loadOrderData() {
  const [b, s, f] = await Promise.all([
    axios.get(`/bom/${selectedOrderId.value}`),
    axios.get('/material-checks'),
    axios.get('/first-articles', { params: { workOrderId: selectedOrderId.value } })
  ])
  bomItems.value = b.data
  materialSetups.value = s.data
  firstArticles.value = f.data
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
    batchNo: actualBatch.value.trim(),
    operator: operator.value
  })
  materialResult.value = data
  const { data: setups } = await axios.get('/material-checks')
  materialSetups.value = setups
}

async function submitFirst() {
  firstResultMessage.value = ''
  const { data } = await axios.post('/first-articles', {
    workOrderId: selectedOrderId.value,
    boardSn: firstBoardSn.value,
    equipmentCode: firstEquipment.value,
    result: firstResult.value,
    inspector: firstInspector.value,
    remark: firstRemark.value
  })
  firstResultMessage.value = data.message
  if (data.success) {
    await loadOrderData()
  }
}

onMounted(async () => {
  const { data } = await axios.get('/workorders')
  workOrders.value = data
  await loadOrderData()
})
</script>

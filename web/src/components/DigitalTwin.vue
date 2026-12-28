<template>
  <div class="twin-page">
    <SmtLine3D
      :machines="equipment"
      :kpis="kpis"
      :work-orders="workOrders"
      :defects="defects"
      standalone
      @back="$emit('back')"
    />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { getDashboard, subscribeUpdates } from '../api'
import SmtLine3D from './SmtLine3D.vue'

defineEmits(['back'])

const overview = ref({})
const kpis = computed(() => overview.value.kpis || {})
const equipment = computed(() => overview.value.equipment || [])
const workOrders = computed(() => overview.value.workOrders || [])
const defects = computed(() => overview.value.defects || [])
let offUpdates = null

async function load() {
  const { data } = await getDashboard()
  overview.value = data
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
.twin-page {
  width: 100vw;
  height: 100vh;
  overflow: hidden;
  background: #040915;
}
.twin-page :deep(.scene-wrap) {
  height: 100vh !important;
  border-radius: 0;
}
</style>

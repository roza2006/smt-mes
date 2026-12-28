<template>
  <div class="page-header">
    <div class="page-header-left">
      <div v-if="icon" class="page-header-icon">{{ icon }}</div>
      <div>
        <h2 class="page-heading">{{ title }}</h2>
        <div v-if="subtitle" class="page-subtitle">{{ subtitle }}</div>
      </div>
    </div>
    <div v-if="$slots.default" class="page-header-actions">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' },
  icon: { type: String, default: '' }
})
</script>

<style scoped>
.page-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px;
  margin-bottom: 16px;
  border-radius: 14px;
  overflow: hidden;
  background: linear-gradient(135deg, #0f766e 0%, #0f172a 100%);
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.14);
  animation: header-in 0.35s ease both;
}

.page-header::after {
  content: '';
  position: absolute;
  right: -50px;
  top: -90px;
  width: 230px;
  height: 230px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(45, 212, 191, 0.28), transparent 68%);
  pointer-events: none;
}

.page-header-left {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-header-icon {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 18px;
  color: #99f6e4;
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(153, 246, 228, 0.25);
}

.page-heading {
  margin: 0;
  color: #fff;
  font-size: 20px;
  letter-spacing: 0.5px;
}

.page-subtitle {
  margin-top: 6px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 12px;
}

.page-header-actions {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

@keyframes header-in {
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
}

@media (max-width: 900px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

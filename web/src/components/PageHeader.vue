<template>
  <div class="page-header">
    <div class="page-header-left">
      <div class="page-eyebrow">
        <span v-if="icon" class="page-header-icon">{{ icon }}</span>
        <span class="page-eyebrow-text">WORKSPACE</span>
      </div>
      <h2 class="page-heading">{{ title }}</h2>
      <div v-if="subtitle" class="page-subtitle">{{ subtitle }}</div>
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
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  padding: 2px 0 20px;
  margin-bottom: 22px;
  border-bottom: 1px solid var(--line, #e6e0d5);
  animation: header-in 0.55s cubic-bezier(0.2, 0.7, 0.2, 1) both;
}

.page-header-left {
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.page-eyebrow {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--muted-2, #8c877c);
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 8.5px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
}

.page-header-icon {
  width: 24px;
  height: 24px;
  border-radius: 7px;
  display: grid;
  place-items: center;
  background: var(--card, #fffdf9);
  border: 1px solid var(--line, #e6e0d5);
  color: var(--brand, #0e7c6b);
  font-size: 11px;
  line-height: 1;
}

.page-heading {
  margin: 9px 0 0;
  color: var(--ink, #0b0c0e);
  font-family: var(--display, "Noto Sans SC", "PingFang SC", "Microsoft YaHei", sans-serif);
  font-size: clamp(26px, 2.3vw, 32px);
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: -0.015em;
}

.page-subtitle {
  margin-top: 8px;
  color: var(--muted, #6e6a60);
  font-size: 12.5px;
  line-height: 1.6;
}

.page-header-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding-bottom: 2px;
}

.page-header-actions :deep(.el-tag) {
  height: 28px;
  padding: 0 12px;
  border-radius: 999px !important;
  background: transparent !important;
  border-color: rgba(11, 12, 14, 0.14) !important;
  color: var(--muted, #6e6a60) !important;
  font-family: "Cascadia Mono", Consolas, monospace;
  font-size: 9px;
  letter-spacing: 0.06em;
}

.page-header-actions :deep(.el-tag .el-tag__content) {
  color: inherit;
}

@keyframes header-in {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 900px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 12px;
  }

  .page-header-actions {
    padding-bottom: 0;
  }
}
</style>

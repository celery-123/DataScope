<template>
  <div class="card placeholder-card" :style="{ minHeight: minHeight }">
    <div class="card-title">{{ title }}</div>
    <div class="placeholder-content">
      <span class="placeholder-icon">{{ icon }}</span>
      <span class="placeholder-label">{{ label }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string
  icon?: string
  label?: string
  minHeight?: string
}>()
</script>

<style scoped>
.placeholder-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.placeholder-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: var(--gap-sm);
  opacity: 0.3;
}

.placeholder-icon {
  font-size: 28px;
  color: var(--blue-primary);
}

.placeholder-label {
  font-size: 12px;
  color: var(--text-muted);
}
</style>

<template>
  <div class="indicator-card card" :class="type">
    <div class="card-title">
      <span class="indicator-icon">{{ icon }}</span>
      {{ title }}
    </div>
    <div class="indicator-value">
      <span class="value-lg" ref="valueRef">{{ displayValue }}</span>
      <span class="indicator-unit" v-if="unit">{{ unit }}</span>
    </div>
    <div class="indicator-footer" v-if="trend !== undefined">
      <span class="trend" :class="trend >= 0 ? 'up' : 'down'">
        {{ trend >= 0 ? '↑' : '↓' }} {{ Math.abs(trend) }}{{ unit }}
      </span>
      <span class="trend-label">较上期</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, computed } from 'vue'

const props = defineProps<{
  title: string
  value: number
  unit?: string
  icon?: string
  type?: 'primary' | 'success' | 'warning' | 'danger'
  trend?: number
}>()

// 数字跳动效果
const displayValue = ref(0)
const animating = ref(false)

watch(
  () => props.value,
  (newVal, oldVal) => {
    if (oldVal === undefined || oldVal === null) {
      displayValue.value = newVal
      return
    }

    if (animating.value) {
      displayValue.value = newVal
      return
    }

    animating.value = true
    const startVal = displayValue.value
    const diff = newVal - startVal
    const duration = 600
    const startTime = performance.now()

    function animate(now: number) {
      const elapsed = now - startTime
      const progress = Math.min(elapsed / duration, 1)
      // easeOutCubic
      const ease = 1 - Math.pow(1 - progress, 3)
      displayValue.value = Math.round(startVal + diff * ease)

      if (progress < 1) {
        requestAnimationFrame(animate)
      } else {
        displayValue.value = newVal
        animating.value = false
      }
    }

    requestAnimationFrame(animate)
  },
  { immediate: true }
)
</script>

<style scoped>
.indicator-card {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;
  overflow: hidden;
}

.indicator-card::after {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
}

.indicator-card.primary::after {
  background: linear-gradient(90deg, var(--blue-primary), transparent);
}

.indicator-card.success::after {
  background: linear-gradient(90deg, var(--color-success), transparent);
}

.indicator-card.warning::after {
  background: linear-gradient(90deg, var(--color-warning), transparent);
}

.indicator-card.danger::after {
  background: linear-gradient(90deg, var(--color-danger), transparent);
}

.indicator-icon {
  font-size: 14px;
}

.indicator-value {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.indicator-unit {
  font-size: 13px;
  color: var(--text-muted);
  font-family: var(--font-mono);
}

.indicator-footer {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: var(--text-muted);
}

.trend {
  font-family: var(--font-mono);
  font-weight: 600;
}

.trend.up {
  color: var(--color-success);
}

.trend.down {
  color: var(--color-danger);
}
</style>

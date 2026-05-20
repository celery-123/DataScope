<template>
  <main class="dashboard-main">
    <!-- 顶部指标卡片行 -->
    <section class="dashboard-row indicators-row">
      <slot name="indicators" />
    </section>

    <!-- 中间图表行 -->
    <section class="dashboard-row charts-row">
      <div class="charts-left">
        <slot name="gauge-temperature" />
      </div>
      <div class="charts-center">
        <slot name="waveform" />
      </div>
      <div class="charts-right">
        <slot name="gauge-pressure" />
      </div>
    </section>

    <!-- 底部行 -->
    <section class="dashboard-row bottom-row">
      <div class="bottom-left">
        <slot name="device-grid" />
      </div>
      <div class="bottom-center">
        <slot name="bar-chart" />
      </div>
      <div class="bottom-right">
        <slot name="alarm-list" />
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
</script>

<style scoped>
.dashboard-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--gap-md);
  padding: var(--gap-md);
  overflow: hidden;
  min-height: 0;
}

/* ===== 指标卡片行 ===== */
.indicators-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--gap-md);
  flex-shrink: 0;
}

/* ===== 中间图表行 ===== */
.charts-row {
  display: grid;
  grid-template-columns: 1fr 2fr 1fr;
  gap: var(--gap-md);
  flex: 1.2;
  min-height: 0;
}

.charts-left,
.charts-center,
.charts-right {
  min-height: 0;
  overflow: hidden;
}

/* ===== 底部行 ===== */
.bottom-row {
  display: grid;
  grid-template-columns: 1.2fr 1fr 1.3fr;
  gap: var(--gap-md);
  flex: 1.5;
  min-height: 0;
}

.bottom-left,
.bottom-center,
.bottom-right {
  min-height: 0;
  overflow: hidden;
}

/* ===== 响应式 ===== */
@media (max-width: 1600px) {
  .charts-row {
    grid-template-columns: 1fr 1.8fr 1fr;
  }
  .bottom-row {
    grid-template-columns: 1fr 1fr 1.2fr;
  }
}

/* 1366×768 小屏适配 */
@media (max-width: 1400px) {
  .indicators-row {
    gap: var(--gap-sm);
  }
  .charts-row {
    grid-template-columns: 1fr 1.6fr 1fr;
    gap: var(--gap-sm);
  }
  .bottom-row {
    grid-template-columns: 1fr 1fr 1.2fr;
    gap: var(--gap-sm);
  }
}

@media (max-height: 800px) {
  .dashboard-main {
    gap: var(--gap-sm);
    padding: var(--gap-sm);
  }
}

@media (max-height: 700px) {
  .dashboard-main {
    gap: var(--gap-xs);
    padding: var(--gap-xs);
  }
  .indicators-row {
    flex-shrink: 0;
  }
}
</style>

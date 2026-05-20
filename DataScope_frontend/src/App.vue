<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useSSE } from './composables/useSSE'
import ParticleBackground from './components/ParticleBackground.vue'
import HeaderBar from './components/HeaderBar.vue'
import Sidebar from './components/Sidebar.vue'
import DashboardLayout from './components/DashboardLayout.vue'
import IndicatorCard from './components/IndicatorCard.vue'
import GaugeChart from './components/GaugeChart.vue'
import WaveformChart from './components/WaveformChart.vue'
import DeviceGrid from './components/DeviceGrid.vue'
import BarChart from './components/BarChart.vue'
import AlarmList from './components/AlarmList.vue'

const { monitorData, connectionStatus, recentAlarms, errorMessage, connect } = useSSE()
const sidebarCollapsed = ref(false)

// 全屏切换
const isFullscreen = ref(false)

function toggleFullscreen() {
  if (!document.fullscreenElement) {
    document.documentElement.requestFullscreen()
    isFullscreen.value = true
  } else {
    document.exitFullscreen()
    isFullscreen.value = false
  }
}

// 监听全屏变化
onMounted(() => {
  document.addEventListener('fullscreenchange', () => {
    isFullscreen.value = !!document.fullscreenElement
  })
})

// 断线重连遮罩
const showDisconnectOverlay = computed(() => {
  return connectionStatus.value === 'disconnected' || connectionStatus.value === 'error'
})

// 指标数据
const totalDevices = computed(() => monitorData.value?.totalDevices ?? 0)
const onlineCount = computed(() => monitorData.value?.onlineCount ?? 0)
const alarmCount = computed(() => monitorData.value?.alarmCount ?? 0)
const todayOutput = computed(() => monitorData.value?.todayOutput ?? 0)

// 仪表盘数据
const currentTemperature = computed(() => monitorData.value?.currentTemperature ?? 0)
const currentPressure = computed(() => monitorData.value?.currentPressure ?? 0)

// 波形图数据
const temperatureHistory = computed(() => monitorData.value?.temperatureHistory ?? [])

// 设备网格数据
const devices = computed(() => monitorData.value?.devices ?? [])

// 区域产量数据
const areaOutput = computed(() => monitorData.value?.areaOutput ?? {})

// 告警数据
const alarms = computed(() => recentAlarms.value)

onMounted(() => {
  connect()
})
</script>

<template>
  <div class="app-layout no-select">
    <!-- 粒子背景 -->
    <ParticleBackground />

    <!-- 主布局 -->
    <HeaderBar @toggle-sidebar="sidebarCollapsed = !sidebarCollapsed" :connection-status="connectionStatus" />
    <div class="app-body">
      <Sidebar :collapsed="sidebarCollapsed" />
      <DashboardLayout>
        <!-- 指标卡片行 -->
        <template #indicators>
          <IndicatorCard
            title="设备总数"
            :value="totalDevices"
            icon="◉"
            type="primary"
          />
          <IndicatorCard
            title="在线数"
            :value="onlineCount"
            icon="●"
            type="success"
          />
          <IndicatorCard
            title="告警数"
            :value="alarmCount"
            icon="⚡"
            type="danger"
          />
          <IndicatorCard
            title="今日产量"
            :value="todayOutput"
            icon="▲"
            type="primary"
            unit="件"
          />
        </template>

        <!-- 中间图表行 -->
        <template #gauge-temperature>
          <GaugeChart
            title="温度"
            :value="currentTemperature"
            :min="0"
            :max="150"
            unit="°C"
          />
        </template>
        <template #waveform>
          <WaveformChart
            title="温度波形"
            :data="temperatureHistory"
            color="#00d4ff"
            :max-value="150"
            :min-value="0"
          />
        </template>
        <template #gauge-pressure>
          <GaugeChart
            title="压力"
            :value="currentPressure"
            :min="0"
            :max="100"
            unit="MPa"
          />
        </template>

        <!-- 底部行 -->
        <template #device-grid>
          <DeviceGrid :devices="devices" />
        </template>
        <template #bar-chart>
          <BarChart :data="areaOutput" />
        </template>
        <template #alarm-list>
          <AlarmList :real-time-alarms="alarms" />
        </template>
      </DashboardLayout>
    </div>

    <!-- 全屏切换按钮 -->
    <button class="fullscreen-btn" @click="toggleFullscreen" :title="isFullscreen ? '退出全屏' : '全屏显示'">
      <svg v-if="!isFullscreen" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M8 3H5a2 2 0 0 0-2 2v3m18 0V5a2 2 0 0 0-2-2h-3m0 18h3a2 2 0 0 0 2-2v-3M3 16v3a2 2 0 0 0 2 2h3" />
      </svg>
      <svg v-else width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M8 3v3a2 2 0 0 1-2 2H3m18 0h-3a2 2 0 0 1-2-2V3m0 18v-3a2 2 0 0 1 2-2h3M3 16h3a2 2 0 0 1 2 2v3" />
      </svg>
    </button>

    <!-- 断线重连遮罩 -->
    <Transition name="overlay">
      <div class="disconnect-overlay" v-if="showDisconnectOverlay">
        <div class="disconnect-content">
          <div class="disconnect-icon">⚡</div>
          <div class="disconnect-title">数据连接中断</div>
          <div class="disconnect-msg">{{ errorMessage || '正在尝试重新连接...' }}</div>
          <button class="reconnect-btn" @click="connect()">手动重连</button>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.app-layout {
  width: 100vw;
  height: 100vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  position: relative;
  z-index: 1;
  background:
    radial-gradient(ellipse at 20% 50%, rgba(0, 212, 255, 0.03) 0%, transparent 60%),
    radial-gradient(ellipse at 80% 20%, rgba(0, 150, 255, 0.02) 0%, transparent 50%),
    var(--bg-primary);
}

.app-body {
  flex: 1;
  display: flex;
  min-height: 0;
  overflow: hidden;
  position: relative;
  z-index: 2;
}

/* ===== 全屏按钮 ===== */
.fullscreen-btn {
  position: fixed;
  bottom: 16px;
  right: 16px;
  z-index: 50;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  background: rgba(0, 0, 0, 0.4);
  color: var(--text-secondary);
  cursor: pointer;
  transition: all var(--transition-fast);
  backdrop-filter: blur(4px);
}

.fullscreen-btn:hover {
  border-color: var(--blue-primary);
  color: var(--blue-primary);
  background: rgba(0, 212, 255, 0.05);
}

/* ===== 断线遮罩 ===== */
.disconnect-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(10, 14, 23, 0.85);
  backdrop-filter: blur(8px);
}

.disconnect-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--gap-md);
  padding: var(--gap-xl) var(--gap-xl) * 2;
}

.disconnect-icon {
  font-size: 48px;
  animation: pulse 1.5s infinite;
}

.disconnect-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--color-danger);
}

.disconnect-msg {
  font-size: 14px;
  color: var(--text-secondary);
}

.reconnect-btn {
  margin-top: var(--gap-sm);
  padding: 8px 24px;
  border: 1px solid var(--blue-primary);
  border-radius: var(--radius-sm);
  background: rgba(0, 212, 255, 0.1);
  color: var(--blue-primary);
  font-size: 14px;
  font-family: var(--font-family);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.reconnect-btn:hover {
  background: rgba(0, 212, 255, 0.2);
}

/* ===== 遮罩过渡动画 ===== */
.overlay-enter-active,
.overlay-leave-active {
  transition: opacity 0.3s ease;
}

.overlay-enter-from,
.overlay-leave-to {
  opacity: 0;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50%      { opacity: 0.4; }
}
</style>

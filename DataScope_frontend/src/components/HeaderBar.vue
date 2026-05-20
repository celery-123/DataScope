<template>
  <header class="header">
    <div class="header-left">
      <button class="sidebar-toggle" @click="toggleSidebar" :title="sidebarCollapsed ? '展开侧边栏' : '收起侧边栏'">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M3 12h18M3 6h18M3 18h18" />
        </svg>
      </button>
      <div class="brand">
        <span class="brand-icon">◈</span>
        <span class="brand-text">DataScope</span>
        <span class="brand-sub">实时监控平台</span>
      </div>
    </div>

    <div class="header-center">
      <div class="nav-tabs">
        <button
          v-for="tab in navTabs"
          :key="tab.key"
          class="nav-tab"
          :class="{ active: activeTab === tab.key }"
          @click="activeTab = tab.key"
        >
          <span class="nav-tab-icon">{{ tab.icon }}</span>
          <span class="nav-tab-text">{{ tab.label }}</span>
        </button>
      </div>
    </div>

    <div class="header-right">
      <div class="header-time">
        <span class="time-value">{{ currentTime }}</span>
        <span class="date-value">{{ currentDate }}</span>
      </div>
      <ConnectionStatus :status="connectionStatus" />
    </div>
  </header>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import ConnectionStatus from './ConnectionStatus.vue'
import type { ConnectionStatus as ConnectionStatusType } from '../composables/useSSE'

const props = defineProps<{
  connectionStatus: ConnectionStatusType
}>()

const emit = defineEmits<{
  toggleSidebar: []
}>()

const sidebarCollapsed = ref(false)
const activeTab = ref('overview')
const currentTime = ref('')
const currentDate = ref('')

const navTabs = [
  { key: 'overview', label: '总览', icon: '◉' },
  { key: 'devices', label: '设备', icon: '⊞' },
  { key: 'alarms', label: '告警', icon: '⚡' },
  { key: 'analysis', label: '分析', icon: '◈' },
]

function toggleSidebar() {
  sidebarCollapsed.value = !sidebarCollapsed.value
  emit('toggleSidebar')
}

let timer: ReturnType<typeof setInterval> | null = null

function updateTime() {
  const now = new Date()
  currentTime.value = now.toLocaleTimeString('zh-CN', { hour12: false })
  currentDate.value = now.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    weekday: 'short',
  })
}

onMounted(() => {
  updateTime()
  timer = setInterval(updateTime, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.header {
  height: var(--header-height);
  background: var(--bg-header);
  border-bottom: 1px solid var(--border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--gap-lg);
  backdrop-filter: blur(10px);
  z-index: 100;
  flex-shrink: 0;
}

/* ===== 左侧 ===== */
.header-left {
  display: flex;
  align-items: center;
  gap: var(--gap-md);
}

.sidebar-toggle {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.sidebar-toggle:hover {
  border-color: var(--blue-primary);
  color: var(--blue-primary);
  background: rgba(0, 212, 255, 0.05);
}

.brand {
  display: flex;
  align-items: baseline;
  gap: var(--gap-sm);
}

.brand-icon {
  font-size: 20px;
  color: var(--blue-primary);
  text-shadow: 0 0 12px var(--blue-glow);
}

.brand-text {
  font-size: 18px;
  font-weight: 700;
  color: var(--text-primary);
  letter-spacing: 1px;
}

.brand-sub {
  font-size: 12px;
  color: var(--text-muted);
  margin-left: 4px;
}

/* ===== 中间导航 ===== */
.header-center {
  display: flex;
  align-items: center;
}

.nav-tabs {
  display: flex;
  gap: var(--gap-xs);
  background: rgba(0, 0, 0, 0.2);
  border-radius: var(--radius-md);
  padding: 3px;
}

.nav-tab {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 16px;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: 13px;
  font-family: var(--font-family);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.nav-tab:hover {
  color: var(--text-primary);
  background: rgba(0, 212, 255, 0.05);
}

.nav-tab.active {
  color: var(--blue-primary);
  background: rgba(0, 212, 255, 0.1);
  text-shadow: 0 0 8px var(--blue-glow);
}

.nav-tab-icon {
  font-size: 14px;
}

/* ===== 右侧 ===== */
.header-right {
  display: flex;
  align-items: center;
  gap: var(--gap-lg);
}

.header-time {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  line-height: 1.3;
}

.time-value {
  font-size: 16px;
  font-weight: 600;
  font-family: var(--font-mono);
  color: var(--text-primary);
}

.date-value {
  font-size: 11px;
  color: var(--text-muted);
}
</style>

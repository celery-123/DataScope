<template>
  <div class="connection-status">
    <span class="status-dot" :class="statusClass"></span>
    <span class="status-text">{{ statusText }}</span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ConnectionStatus as ConnectionStatusType } from '../composables/useSSE'

const props = defineProps<{
  status: ConnectionStatusType
}>()

const statusClass = computed(() => {
  switch (props.status) {
    case 'connected':    return 'connected'
    case 'connecting':   return 'connecting'
    case 'error':
    case 'disconnected': return 'disconnected'
    default:             return 'idle'
  }
})

const statusText = computed(() => {
  switch (props.status) {
    case 'connected':    return '已连接'
    case 'connecting':   return '连接中'
    case 'error':        return '异常'
    case 'disconnected': return '已断开'
    default:             return '未连接'
  }
})
</script>

<style scoped>
.connection-status {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 14px;
  background: rgba(0, 0, 0, 0.3);
  border: 1px solid var(--border-color);
  border-radius: 20px;
  font-size: 12px;
  color: var(--text-secondary);
}

.status-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--text-muted);
  flex-shrink: 0;
}

/* 已连接 */
.status-dot.connected {
  background: var(--color-success);
  box-shadow: 0 0 8px rgba(0, 255, 136, 0.6);
}

/* 连接中 */
.status-dot.connecting {
  background: var(--color-warning);
  box-shadow: 0 0 8px rgba(255, 170, 0, 0.6);
  animation: pulse 0.8s infinite;
}

/* 断开/异常 */
.status-dot.disconnected {
  background: var(--color-danger);
  box-shadow: 0 0 8px rgba(255, 68, 68, 0.6);
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50%      { opacity: 0.3; }
}
</style>

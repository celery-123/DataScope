<template>
  <aside class="sidebar" :class="{ collapsed: collapsed }">
    <nav class="sidebar-nav">
      <button
        v-for="item in menuItems"
        :key="item.key"
        class="sidebar-item"
        :class="{ active: activeKey === item.key }"
        :title="item.label"
        @click="activeKey = item.key"
      >
        <span class="sidebar-item-icon">{{ item.icon }}</span>
        <span class="sidebar-item-label" v-show="!collapsed">{{ item.label }}</span>
      </button>
    </nav>

    <div class="sidebar-footer" v-show="!collapsed">
      <div class="sidebar-version">v1.0.0</div>
    </div>
  </aside>
</template>

<script setup lang="ts">
import { ref } from 'vue'

defineProps<{
  collapsed: boolean
}>()

const activeKey = ref('overview')

const menuItems = [
  { key: 'overview', label: '总览', icon: '◉' },
  { key: 'devices', label: '设备', icon: '⊞' },
  { key: 'alarms', label: '告警', icon: '⚡' },
  { key: 'analysis', label: '分析', icon: '◈' },
  { key: 'settings', label: '设置', icon: '⚙' },
]
</script>

<style scoped>
.sidebar {
  width: 180px;
  background: var(--bg-sidebar);
  border-right: 1px solid var(--border-color);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transition: width var(--transition-normal);
  flex-shrink: 0;
  overflow: hidden;
  backdrop-filter: blur(10px);
}

.sidebar.collapsed {
  width: var(--sidebar-width);
}

/* ===== 导航项 ===== */
.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--gap-sm);
}

.sidebar-item {
  display: flex;
  align-items: center;
  gap: var(--gap-sm);
  padding: 10px 12px;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-secondary);
  font-size: 13px;
  font-family: var(--font-family);
  cursor: pointer;
  transition: all var(--transition-fast);
  white-space: nowrap;
  overflow: hidden;
}

.sidebar-item:hover {
  color: var(--text-primary);
  background: rgba(0, 212, 255, 0.05);
}

.sidebar-item.active {
  color: var(--blue-primary);
  background: rgba(0, 212, 255, 0.1);
  border-left: 2px solid var(--blue-primary);
}

.sidebar-item-icon {
  font-size: 16px;
  flex-shrink: 0;
  width: 20px;
  text-align: center;
}

.sidebar-item-label {
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ===== 底部 ===== */
.sidebar-footer {
  padding: var(--gap-md);
  border-top: 1px solid var(--border-color);
}

.sidebar-version {
  font-size: 11px;
  color: var(--text-muted);
  text-align: center;
  font-family: var(--font-mono);
}
</style>

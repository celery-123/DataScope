<template>
  <div class="card alarm-card">
    <div class="card-title">
      告警列表
      <span class="alarm-count" v-if="alarms.length > 0">{{ alarms.length }}</span>
    </div>

    <!-- 筛选按钮 -->
    <div class="alarm-filters">
      <button
        v-for="f in filters"
        :key="f.value"
        class="filter-btn"
        :class="{ active: activeFilter === f.value, [f.cls]: activeFilter === f.value }"
        @click="activeFilter = f.value"
      >
        {{ f.label }}
      </button>
    </div>

    <!-- 虚拟列表 -->
    <div
      class="alarm-list-container"
      ref="containerRef"
      @scroll="onScroll"
    >
      <div
        class="alarm-list-phantom"
        :style="{ height: `${totalHeight}px` }"
      ></div>
      <div
        class="alarm-list-content"
        :style="{ transform: `translateY(${offsetY}px)` }"
      >
        <div
          v-for="(alarm, idx) in visibleData"
          :key="alarm.id"
          class="alarm-item"
          :class="levelClass(alarm.level)"
        >
          <div class="alarm-item-header">
            <span class="alarm-level-dot" :class="levelClass(alarm.level)"></span>
            <span class="alarm-level-text">{{ levelText(alarm.level) }}</span>
            <span class="alarm-time">{{ formatTime(alarm.time) }}</span>
          </div>
          <div class="alarm-item-body">
            <span class="alarm-device">{{ alarm.deviceName }}</span>
            <span class="alarm-content">{{ alarm.content }}</span>
            <span class="alarm-value">{{ alarm.value.toFixed(1) }}{{ alarm.unit }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 新告警提示 -->
    <div class="new-alarm-tip" v-if="hasNewAlarm" @click="scrollToTop">
      <span class="new-alarm-text">↑ 有新告警，点击查看</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { useVirtualList } from '../composables/useVirtualList'
import { get } from '../utils/request'
import type { AlarmRecord, PageResult } from '../types'

const props = defineProps<{
  realTimeAlarms: AlarmRecord[]
}>()

// 筛选
const activeFilter = ref(0) // 0=全部
const filters = [
  { value: 0, label: '全部', cls: 'filter-all' },
  { value: 1, label: '普通', cls: 'filter-normal' },
  { value: 2, label: '严重', cls: 'filter-severe' },
  { value: 3, label: '紧急', cls: 'filter-critical' },
]

// 合并实时告警与历史告警
const historicalAlarms = ref<AlarmRecord[]>([])
const allAlarms = computed(() => {
  // 实时告警在前面
  const realTime = [...props.realTimeAlarms]
  const historical = historicalAlarms.value
  // 去重（按id）
  const existingIds = new Set(realTime.map(a => a.id))
  const uniqueHistorical = historical.filter(a => !existingIds.has(a.id))
  return [...realTime, ...uniqueHistorical]
})

const alarms = computed(() => {
  if (activeFilter.value === 0) return allAlarms.value
  return allAlarms.value.filter(a => a.level === activeFilter.value)
})

const alarmsRef = computed(() => alarms.value)
const {
  visibleData,
  totalHeight,
  offsetY,
  scrollTop,
  containerRef,
  onScroll,
  scrollToTop,
  startIndex,
} = useVirtualList(alarmsRef, { itemHeight: 64, buffer: 5 })

// 新告警提示
const hasNewAlarm = ref(false)
const prevAlarmCount = ref(0)

watch(
  () => props.realTimeAlarms.length,
  (newLen) => {
    if (newLen > prevAlarmCount.value && startIndex.value > 5) {
      hasNewAlarm.value = true
    }
    prevAlarmCount.value = newLen
  }
)

watch(hasNewAlarm, (val) => {
  if (val) {
    setTimeout(() => { hasNewAlarm.value = false }, 5000)
  }
})

// 加载历史告警
const currentPage = ref(1)
const pageSize = 100
const loadingMore = ref(false)

async function loadHistoryAlarms() {
  if (loadingMore.value) return
  loadingMore.value = true
  try {
    const result = await get<PageResult<AlarmRecord>>('/api/alarms', {
      page: currentPage.value,
      size: pageSize,
      level: activeFilter.value,
    })
    historicalAlarms.value = result.list
    currentPage.value++
  } catch (e) {
    console.error('加载历史告警失败:', e)
  } finally {
    loadingMore.value = false
  }
}

// 监听滚动到顶部加载更多
watch(scrollTop, (val) => {
  if (val < 50 && !loadingMore.value) {
    // 滚到顶部触发加载更多
  }
})

onMounted(() => {
  loadHistoryAlarms()
})

// 等级相关
function levelClass(level: number): string {
  switch (level) {
    case 1: return 'level-normal'
    case 2: return 'level-severe'
    case 3: return 'level-critical'
    default: return 'level-normal'
  }
}

function levelText(level: number): string {
  switch (level) {
    case 1: return '普通'
    case 2: return '严重'
    case 3: return '紧急'
    default: return '未知'
  }
}

function formatTime(time: string): string {
  if (!time) return ''
  // 处理 ISO 格式或 LocalDateTime 格式
  const d = new Date(time.replace(' ', 'T'))
  if (isNaN(d.getTime())) return time
  return d.toLocaleTimeString('zh-CN', { hour12: false })
}
</script>

<style scoped>
.alarm-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  position: relative;
}

.alarm-count {
  font-size: 11px;
  font-family: var(--font-mono);
  background: rgba(255, 68, 68, 0.2);
  color: var(--color-danger);
  padding: 1px 8px;
  border-radius: 10px;
}

/* ===== 筛选按钮 ===== */
.alarm-filters {
  display: flex;
  gap: var(--gap-xs);
  margin-bottom: var(--gap-sm);
}

.filter-btn {
  padding: 3px 10px;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--text-muted);
  font-size: 11px;
  font-family: var(--font-family);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.filter-btn:hover {
  color: var(--text-secondary);
  border-color: var(--text-muted);
}

.filter-btn.active {
  border-color: var(--blue-primary);
  color: var(--blue-primary);
}

.filter-btn.active.filter-normal {
  border-color: var(--color-info);
  color: var(--color-info);
}

.filter-btn.active.filter-severe {
  border-color: var(--color-warning);
  color: var(--color-warning);
}

.filter-btn.active.filter-critical {
  border-color: var(--color-danger);
  color: var(--color-danger);
}

/* ===== 虚拟列表容器 ===== */
.alarm-list-container {
  flex: 1;
  overflow-y: auto;
  position: relative;
  min-height: 0;
}

.alarm-list-phantom {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
}

.alarm-list-content {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
}

/* ===== 告警项 ===== */
.alarm-item {
  padding: 8px 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);
  transition: background var(--transition-fast);
}

.alarm-item:hover {
  background: rgba(255, 255, 255, 0.03);
}

.alarm-item-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 4px;
}

.alarm-level-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  flex-shrink: 0;
}

.alarm-level-dot.level-normal {
  background: var(--color-info);
  box-shadow: 0 0 4px rgba(0, 212, 255, 0.5);
}

.alarm-level-dot.level-severe {
  background: var(--color-warning);
  box-shadow: 0 0 4px rgba(255, 170, 0, 0.5);
}

.alarm-level-dot.level-critical {
  background: var(--color-danger);
  box-shadow: 0 0 4px rgba(255, 68, 68, 0.5);
}

.alarm-level-text {
  font-size: 11px;
  font-weight: 600;
}

.level-normal .alarm-level-text { color: var(--color-info); }
.level-severe .alarm-level-text { color: var(--color-warning); }
.level-critical .alarm-level-text { color: var(--color-danger); }

.alarm-time {
  margin-left: auto;
  font-size: 10px;
  color: var(--text-muted);
  font-family: var(--font-mono);
}

.alarm-item-body {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--text-secondary);
}

.alarm-device {
  color: var(--text-primary);
  font-weight: 500;
}

.alarm-value {
  margin-left: auto;
  font-family: var(--font-mono);
  font-size: 11px;
}

/* ===== 新告警提示 ===== */
.new-alarm-tip {
  position: absolute;
  top: 80px;
  left: 50%;
  transform: translateX(-50%);
  background: rgba(255, 68, 68, 0.15);
  border: 1px solid rgba(255, 68, 68, 0.3);
  border-radius: var(--radius-sm);
  padding: 4px 16px;
  cursor: pointer;
  z-index: 10;
  animation: fadeIn 0.3s ease;
}

.new-alarm-text {
  font-size: 12px;
  color: var(--color-danger);
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateX(-50%) translateY(-8px); }
  to   { opacity: 1; transform: translateX(-50%) translateY(0); }
}
</style>

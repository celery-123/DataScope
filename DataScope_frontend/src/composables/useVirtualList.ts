// composables/useVirtualList.ts

import { ref, computed, onMounted, onUnmounted, type Ref } from 'vue'

/**
 * 虚拟列表 composable
 * 
 * 职责：
 * 1. 固定行高计算
 * 2. 可视区域行数计算
 * 3. 缓冲行
 * 4. 滚动计算
 * 5. ResizeObserver
 * 
 * 使用示例：
 * const { visibleData, containerProps, listProps, scrollToTop } = useVirtualList(data, 36)
 */

interface VirtualListOptions {
  /** 每行高度，默认 36px */
  itemHeight?: number
  /** 上下缓冲行数，默认 5 */
  buffer?: number
}

export function useVirtualList<T>(
  data: Ref<T[]>,
  options: VirtualListOptions = {}
) {
  const { itemHeight = 36, buffer = 5 } = options

  // 容器尺寸
  const containerHeight = ref(0)
  const scrollTop = ref(0)

  // 计算属性
  const totalHeight = computed(() => data.value.length * itemHeight)

  const visibleCount = computed(() =>
    Math.ceil(containerHeight.value / itemHeight)
  )

  const startIndex = computed(() => {
    const raw = Math.floor(scrollTop.value / itemHeight) - buffer
    return Math.max(0, raw)
  })

  const endIndex = computed(() => {
    const raw = startIndex.value + visibleCount.value + buffer * 2
    return Math.min(data.value.length, raw)
  })

  const visibleData = computed(() =>
    data.value.slice(startIndex.value, endIndex.value)
  )

  const offsetY = computed(() => startIndex.value * itemHeight)

  // 滚动事件处理
  function onScroll(e: Event) {
    const target = e.target as HTMLElement
    scrollTop.value = target.scrollTop
  }

  // 滚动到顶部
  function scrollToTop() {
    scrollTop.value = 0
  }

  // 滚动到指定索引
  function scrollToIndex(index: number) {
    scrollTop.value = index * itemHeight
  }

  // 容器 ref
  const containerRef = ref<HTMLElement | null>(null)
  let resizeObserver: ResizeObserver | null = null

  onMounted(() => {
    if (containerRef.value) {
      containerHeight.value = containerRef.value.clientHeight

      resizeObserver = new ResizeObserver((entries) => {
        for (const entry of entries) {
          containerHeight.value = entry.contentRect.height
        }
      })
      resizeObserver.observe(containerRef.value)
    }
  })

  onUnmounted(() => {
    if (resizeObserver) {
      resizeObserver.disconnect()
    }
  })

  return {
    visibleData,
    startIndex,
    endIndex,
    totalHeight,
    offsetY,
    scrollTop,
    containerRef,
    onScroll,
    scrollToTop,
    scrollToIndex,
    itemHeight,
  }
}

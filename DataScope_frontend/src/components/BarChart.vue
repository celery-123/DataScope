<template>
  <div class="card bar-chart-card">
    <div class="card-title">区域产量</div>
    <div class="bar-wrapper" ref="wrapperRef">
      <canvas ref="canvasRef"></canvas>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue'

const props = defineProps<{
  data: Record<string, number>
}>()

const canvasRef = ref<HTMLCanvasElement | null>(null)
const wrapperRef = ref<HTMLDivElement | null>(null)

let animFrameId: number | null = null
let resizeObserver: ResizeObserver | null = null
// 柱子入场动画进度 0 -> 1
const animProgress = ref(0)
// 存储上一次的柱高（用于过渡动画）
const prevHeights: Record<string, number> = {}
const currentHeights: Record<string, number> = {}

const BAR_COLORS = [
  '#00d4ff',
  '#00b8d4',
  '#0098d4',
  '#0078d4',
  '#0058d4',
]

const PADDING = { top: 16, right: 16, bottom: 32, left: 16 }

function draw() {
  const canvas = canvasRef.value
  const wrapper = wrapperRef.value
  if (!canvas || !wrapper) return

  const rect = wrapper.getBoundingClientRect()
  const w = Math.floor(rect.width)
  const h = Math.floor(rect.height)
  if (w === 0 || h === 0) return

  const dpr = window.devicePixelRatio || 1
  canvas.width = w * dpr
  canvas.height = h * dpr
  canvas.style.width = `${w}px`
  canvas.style.height = `${h}px`

  const ctx = canvas.getContext('2d')!
  ctx.scale(dpr, dpr)
  ctx.clearRect(0, 0, w, h)

  const areas = Object.keys(props.data)
  if (areas.length === 0) return

  const values = areas.map(k => props.data[k] ?? 0)
  const maxVal = Math.max(...values, 1)

  const plotW = w - PADDING.left - PADDING.right
  const plotH = h - PADDING.top - PADDING.bottom
  const barW = plotW / areas.length * 0.6
  const barGap = plotW / areas.length * 0.4

  for (let i = 0; i < areas.length; i++) {
    const area = areas[i]
    const value = values[i]
    const targetH = (value / maxVal) * plotH

    // 平滑过渡
    if (!(area in currentHeights)) {
      currentHeights[area] = 0
    }
    currentHeights[area] += (targetH - currentHeights[area]) * 0.1

    const barH = currentHeights[area] * animProgress.value
    const x = PADDING.left + i * (barW + barGap) + barGap / 2
    const y = PADDING.top + plotH - barH

    // 柱子渐变
    const gradient = ctx.createLinearGradient(x, y, x, PADDING.top + plotH)
    gradient.addColorStop(0, BAR_COLORS[i % BAR_COLORS.length])
    gradient.addColorStop(1, BAR_COLORS[i % BAR_COLORS.length] + '40')

    // 绘制圆角柱子
    const radius = Math.min(4, barW / 2)
    ctx.beginPath()
    ctx.moveTo(x + radius, y)
    ctx.lineTo(x + barW - radius, y)
    ctx.arcTo(x + barW, y, x + barW, y + radius, radius)
    ctx.lineTo(x + barW, PADDING.top + plotH)
    ctx.lineTo(x, PADDING.top + plotH)
    ctx.lineTo(x, y + radius)
    ctx.arcTo(x, y, x + radius, y, radius)
    ctx.closePath()
    ctx.fillStyle = gradient
    ctx.fill()

    // 柱顶发光
    ctx.beginPath()
    ctx.moveTo(x, y)
    ctx.lineTo(x + barW, y)
    ctx.strokeStyle = BAR_COLORS[i % BAR_COLORS.length]
    ctx.lineWidth = 2
    ctx.stroke()

    // 数值标签
    ctx.fillStyle = BAR_COLORS[i % BAR_COLORS.length]
    ctx.font = 'bold 11px Consolas, monospace'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'bottom'
    if (barH > 20) {
      ctx.fillText(value.toString(), x + barW / 2, y - 4)
    }

    // 区域标签
    ctx.fillStyle = 'rgba(255,255,255,0.4)'
    ctx.font = '11px sans-serif'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'top'
    ctx.fillText(area, x + barW / 2, PADDING.top + plotH + 6)
  }
}

// 入场动画
let startTime = 0
function animationLoop(timestamp: number) {
  if (!startTime) startTime = timestamp
  const elapsed = timestamp - startTime

  // 1秒入场
  animProgress.value = Math.min(elapsed / 1000, 1)

  draw()
  animFrameId = requestAnimationFrame(animationLoop)
}

watch(() => props.data, () => {
  // 数据变化时重置入场动画
}, { deep: true })

onMounted(() => {
  if (wrapperRef.value) {
    resizeObserver = new ResizeObserver(() => draw())
    resizeObserver.observe(wrapperRef.value)
  }
  animFrameId = requestAnimationFrame(animationLoop)
})

onUnmounted(() => {
  if (animFrameId !== null) cancelAnimationFrame(animFrameId)
  if (resizeObserver) resizeObserver.disconnect()
})
</script>

<style scoped>
.bar-chart-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.bar-wrapper {
  flex: 1;
  min-height: 0;
  position: relative;
}

.bar-wrapper canvas {
  display: block;
}
</style>

<template>
  <div class="card waveform-card">
    <div class="card-title">{{ title }}</div>
    <div class="waveform-wrapper" ref="wrapperRef">
      <canvas ref="canvasRef"></canvas>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { createOffscreenCanvas } from '../utils/canvasHelper'
import type { DataPoint } from '../types'

const props = withDefaults(defineProps<{
  title: string
  data: DataPoint[]
  color?: string
  maxValue?: number
  minValue?: number
}>(), {
  color: '#00d4ff',
  maxValue: 150,
  minValue: 0,
})

const canvasRef = ref<HTMLCanvasElement | null>(null)
const wrapperRef = ref<HTMLDivElement | null>(null)

let offscreenCanvas: HTMLCanvasElement | null = null
let offscreenCtx: CanvasRenderingContext2D | null = null
let animFrameId: number | null = null
let resizeObserver: ResizeObserver | null = null

// 网格参数
const PADDING = { top: 20, right: 16, bottom: 28, left: 48 }
const GRID_ROWS = 4
const GRID_COLS = 6

/**
 * 绘制网格背景到离屏 Canvas（缓存静态内容）
 */
function drawGrid(w: number, h: number) {
  const dpr = window.devicePixelRatio || 1
  const { canvas, ctx } = createOffscreenCanvas(w, h)
  offscreenCanvas = canvas
  offscreenCtx = ctx

  const plotW = w - PADDING.left - PADDING.right
  const plotH = h - PADDING.top - PADDING.bottom

  // 背景
  ctx.fillStyle = 'rgba(0,0,0,0.2)'
  ctx.fillRect(PADDING.left, PADDING.top, plotW, plotH)

  // 水平网格线 + Y 轴标签
  for (let i = 0; i <= GRID_ROWS; i++) {
    const y = PADDING.top + (i / GRID_ROWS) * plotH
    ctx.beginPath()
    ctx.moveTo(PADDING.left, y)
    ctx.lineTo(PADDING.left + plotW, y)
    ctx.strokeStyle = 'rgba(255,255,255,0.06)'
    ctx.lineWidth = 1
    ctx.stroke()

    // Y轴标签
    const val = props.maxValue - (i / GRID_ROWS) * (props.maxValue - props.minValue)
    ctx.fillStyle = 'rgba(255,255,255,0.3)'
    ctx.font = '10px Consolas, monospace'
    ctx.textAlign = 'right'
    ctx.textBaseline = 'middle'
    ctx.fillText(val.toFixed(0), PADDING.left - 6, y)
  }

  // 垂直网格线 + X 轴标签
  for (let i = 0; i <= GRID_COLS; i++) {
    const x = PADDING.left + (i / GRID_COLS) * plotW
    ctx.beginPath()
    ctx.moveTo(x, PADDING.top)
    ctx.lineTo(x, PADDING.top + plotH)
    ctx.strokeStyle = 'rgba(255,255,255,0.04)'
    ctx.lineWidth = 1
    ctx.stroke()

    // X轴标签（-60s ~ 0s）
    const seconds = -60 + (i / GRID_COLS) * 60
    ctx.fillStyle = 'rgba(255,255,255,0.25)'
    ctx.font = '10px Consolas, monospace'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'top'
    ctx.fillText(`${seconds.toFixed(0)}s`, x, PADDING.top + plotH + 6)
  }

  // 边框
  ctx.strokeStyle = 'rgba(255,255,255,0.1)'
  ctx.lineWidth = 1
  ctx.strokeRect(PADDING.left, PADDING.top, plotW, plotH)
}

/**
 * 绘制数据折线和渐变填充
 */
function drawData(
  ctx: CanvasRenderingContext2D,
  w: number,
  h: number,
  data: DataPoint[]
) {
  if (data.length < 2) return

  const plotW = w - PADDING.left - PADDING.right
  const plotH = h - PADDING.top - PADDING.bottom
  const range = props.maxValue - props.minValue

  // 时间范围：最近60秒
  const now = data[data.length - 1].time
  const startTime = now - 60000

  // 数据点映射
  const points = data
    .filter(p => p.time >= startTime)
    .map(p => ({
      x: PADDING.left + ((p.time - startTime) / 60000) * plotW,
      y: PADDING.top + (1 - (p.value - props.minValue) / range) * plotH,
    }))

  if (points.length < 2) return

  // 渐变填充
  const gradient = ctx.createLinearGradient(0, PADDING.top, 0, PADDING.top + plotH)
  gradient.addColorStop(0, props.color + '30')
  gradient.addColorStop(0.5, props.color + '10')
  gradient.addColorStop(1, props.color + '00')

  ctx.beginPath()
  ctx.moveTo(points[0].x, PADDING.top + plotH)
  for (const p of points) {
    ctx.lineTo(p.x, p.y)
  }
  ctx.lineTo(points[points.length - 1].x, PADDING.top + plotH)
  ctx.closePath()
  ctx.fillStyle = gradient
  ctx.fill()

  // 折线
  ctx.beginPath()
  ctx.moveTo(points[0].x, points[0].y)
  for (let i = 1; i < points.length; i++) {
    ctx.lineTo(points[i].x, points[i].y)
  }
  ctx.strokeStyle = props.color
  ctx.lineWidth = 2
  ctx.lineJoin = 'round'
  ctx.stroke()

  // 折线发光
  ctx.beginPath()
  ctx.moveTo(points[0].x, points[0].y)
  for (let i = 1; i < points.length; i++) {
    ctx.lineTo(points[i].x, points[i].y)
  }
  ctx.strokeStyle = props.color + '40'
  ctx.lineWidth = 6
  ctx.stroke()

  // 最新数据点
  const last = points[points.length - 1]
  ctx.beginPath()
  ctx.arc(last.x, last.y, 4, 0, Math.PI * 2)
  ctx.fillStyle = props.color
  ctx.fill()

  ctx.beginPath()
  ctx.arc(last.x, last.y, 8, 0, Math.PI * 2)
  ctx.fillStyle = props.color + '30'
  ctx.fill()

  // 当前值标签
  const lastVal = data[data.length - 1].value
  ctx.fillStyle = props.color
  ctx.font = 'bold 12px Consolas, monospace'
  ctx.textAlign = 'left'
  ctx.textBaseline = 'bottom'
  ctx.fillText(lastVal.toFixed(1), last.x + 10, last.y - 4)
}

/**
 * 主绘制函数
 */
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

  // 检查离屏缓存是否需要重建
  if (!offscreenCanvas || offscreenCanvas.width !== w * dpr || offscreenCanvas.height !== h * dpr) {
    drawGrid(w, h)
  }

  // 绘制缓存的网格背景
  ctx.drawImage(offscreenCanvas!, 0, 0, w, h)

  // 绘制数据
  if (props.data.length > 0) {
    drawData(ctx, w, h, props.data)
  }
}

// 监听数据变化，标记需要重绘
watch(
  () => props.data,
  () => {
    // 使离屏缓存失效（因为数据变了，但网格不变，只是数据层需要重绘）
    // draw() 每帧都会重绘数据层
  },
  { deep: true }
)

// 定时刷新
let lastDrawTime = 0

function animationLoop(timestamp: number) {
  // 每秒最多重绘 ~30fps，节省性能
  if (timestamp - lastDrawTime >= 33) {
    draw()
    lastDrawTime = timestamp
  }
  animFrameId = requestAnimationFrame(animationLoop)
}

onMounted(() => {
  if (wrapperRef.value) {
    resizeObserver = new ResizeObserver(() => {
      // 窗口大小变化时重建离屏缓存
      offscreenCanvas = null
      offscreenCtx = null
      draw()
    })
    resizeObserver.observe(wrapperRef.value)
  }

  draw()
  animFrameId = requestAnimationFrame(animationLoop)
})

onUnmounted(() => {
  if (animFrameId !== null) {
    cancelAnimationFrame(animFrameId)
  }
  if (resizeObserver) {
    resizeObserver.disconnect()
  }
})
</script>

<style scoped>
.waveform-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.waveform-wrapper {
  flex: 1;
  min-height: 0;
  position: relative;
}

.waveform-wrapper canvas {
  display: block;
}
</style>

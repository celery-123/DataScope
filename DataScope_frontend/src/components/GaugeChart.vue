<template>
  <div class="card gauge-card">
    <div class="card-title">{{ title }}</div>
    <div class="gauge-wrapper" ref="wrapperRef">
      <canvas ref="canvasRef"></canvas>
    </div>
    <div class="gauge-info">
      <span class="gauge-value">{{ animatedValue.toFixed(1) }}</span>
      <span class="gauge-unit">{{ unit }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { setupHiDPI, resizeCanvasToContainer, lerp, clamp } from '../utils/canvasHelper'

const props = withDefaults(defineProps<{
  title: string
  value: number
  min?: number
  max?: number
  unit?: string
  /** 三段颜色分界点 [0-0.6绿, 0.6-0.85黄, 0.85-1红] */
}>(), {
  min: 0,
  max: 100,
  unit: '',
})

const canvasRef = ref<HTMLCanvasElement | null>(null)
const wrapperRef = ref<HTMLDivElement | null>(null)

// 动画状态
const animatedValue = ref(0)
let currentAngle = -Math.PI * 0.75 // 起始角度
let targetAngle = -Math.PI * 0.75
let animationFrameId: number | null = null

// 颜色定义
const arcColors = [
  { threshold: 0.6, color: '#00ff88', glow: 'rgba(0,255,136,0.3)' },
  { threshold: 0.85, color: '#ffaa00', glow: 'rgba(255,170,0,0.3)' },
  { threshold: 1.0, color: '#ff4444', glow: 'rgba(255,68,68,0.3)' },
]

const START_ANGLE = -Math.PI * 0.75
const END_ANGLE = Math.PI * 0.75
const TOTAL_ARC = END_ANGLE - START_ANGLE

function valueToAngle(val: number): number {
  const ratio = clamp((val - props.min) / (props.max - props.min), 0, 1)
  return START_ANGLE + ratio * TOTAL_ARC
}

function getArcColor(ratio: number): { color: string; glow: string } {
  for (const arc of arcColors) {
    if (ratio <= arc.threshold) return arc
  }
  return arcColors[arcColors.length - 1]
}

function draw() {
  const canvas = canvasRef.value
  const wrapper = wrapperRef.value
  if (!canvas || !wrapper) return

  const { width, height } = wrapper.getBoundingClientRect()
  if (width === 0 || height === 0) return

  const dpr = window.devicePixelRatio || 1
  canvas.width = width * dpr
  canvas.height = (height - 36) * dpr // 留出底部信息空间
  canvas.style.width = `${width}px`
  canvas.style.height = `${height - 36}px`

  const ctx = canvas.getContext('2d')!
  ctx.scale(dpr, dpr)

  const w = width
  const h = height - 36
  if (w < 20 || h < 20) return
  const cx = w / 2
  const cy = h / 2 + 8
  const outerR = Math.max(Math.min(w, h) / 2 - 16, 2)
  const innerR = Math.max(outerR - 14, 1)

  ctx.clearRect(0, 0, w, h)

  // ===== 绘制背景弧 =====
  ctx.beginPath()
  ctx.arc(cx, cy, (outerR + innerR) / 2, START_ANGLE, END_ANGLE)
  ctx.strokeStyle = 'rgba(255,255,255,0.06)'
  ctx.lineWidth = outerR - innerR
  ctx.lineCap = 'butt'
  ctx.stroke()

  // ===== 绘制颜色弧段 =====
  const ratio = clamp((animatedValue.value - props.min) / (props.max - props.min), 0, 1)
  const currentRatio = (currentAngle - START_ANGLE) / TOTAL_ARC

  // 绘制各颜色段
  let prevThreshold = 0
  for (const arc of arcColors) {
    if (currentRatio <= prevThreshold) break

    const segStart = START_ANGLE + prevThreshold * TOTAL_ARC
    const segEnd = START_ANGLE + Math.min(currentRatio, arc.threshold) * TOTAL_ARC

    ctx.beginPath()
    ctx.arc(cx, cy, (outerR + innerR) / 2, segStart, segEnd)
    ctx.strokeStyle = arc.color
    ctx.lineWidth = outerR - innerR
    ctx.lineCap = 'butt'
    ctx.stroke()

    // 发光效果
    ctx.beginPath()
    ctx.arc(cx, cy, (outerR + innerR) / 2, segStart, segEnd)
    ctx.strokeStyle = arc.glow
    ctx.lineWidth = (outerR - innerR) + 8
    ctx.lineCap = 'butt'
    ctx.stroke()

    prevThreshold = arc.threshold
  }

  // ===== 绘制刻度线 =====
  const tickCount = 10
  for (let i = 0; i <= tickCount; i++) {
    const angle = START_ANGLE + (i / tickCount) * TOTAL_ARC
    const cos = Math.cos(angle)
    const sin = Math.sin(angle)
    const tickOuterR = outerR + 4
    const tickInnerR = outerR + (i % 5 === 0 ? 12 : 8)

    ctx.beginPath()
    ctx.moveTo(cx + cos * tickOuterR, cy + sin * tickOuterR)
    ctx.lineTo(cx + cos * tickInnerR, cy + sin * tickInnerR)
    ctx.strokeStyle = 'rgba(255,255,255,0.15)'
    ctx.lineWidth = i % 5 === 0 ? 1.5 : 0.5
    ctx.stroke()
  }

  // ===== 绘制指针 =====
  const needleR = innerR - 8
  const needleAngle = currentAngle
  const nx = cx + Math.cos(needleAngle) * needleR
  const ny = cy + Math.sin(needleAngle) * needleR

  // 指针线
  ctx.beginPath()
  ctx.moveTo(cx, cy)
  ctx.lineTo(nx, ny)
  const needleColor = getArcColor(currentRatio)
  ctx.strokeStyle = needleColor.color
  ctx.lineWidth = 2
  ctx.lineCap = 'round'
  ctx.stroke()

  // 指针发光
  ctx.beginPath()
  ctx.moveTo(cx, cy)
  ctx.lineTo(nx, ny)
  ctx.strokeStyle = needleColor.glow
  ctx.lineWidth = 6
  ctx.stroke()

  // 中心圆点
  ctx.beginPath()
  ctx.arc(cx, cy, 5, 0, Math.PI * 2)
  ctx.fillStyle = needleColor.color
  ctx.fill()

  ctx.beginPath()
  ctx.arc(cx, cy, 2, 0, Math.PI * 2)
  ctx.fillStyle = '#fff'
  ctx.fill()
}

// 动画循环
function animationLoop() {
  const newAngle = valueToAngle(animatedValue.value)

  // 平滑过渡
  currentAngle = lerp(currentAngle, newAngle, 0.08)

  // 接近目标时停止
  if (Math.abs(currentAngle - newAngle) < 0.001) {
    currentAngle = newAngle
  }

  draw()
  animationFrameId = requestAnimationFrame(animationLoop)
}

// 监听数据变化
watch(
  () => props.value,
  (newVal) => {
    animatedValue.value = newVal
  }
)

// 自适应大小
let resizeObserver: ResizeObserver | null = null

onMounted(() => {
  // 初始绘制
  if (wrapperRef.value) {
    resizeObserver = new ResizeObserver(() => {
      draw()
    })
    resizeObserver.observe(wrapperRef.value)
  }

  animatedValue.value = props.value
  currentAngle = valueToAngle(props.value)
  animationLoop()
})

onUnmounted(() => {
  if (animationFrameId !== null) {
    cancelAnimationFrame(animationFrameId)
  }
  if (resizeObserver) {
    resizeObserver.disconnect()
  }
})
</script>

<style scoped>
.gauge-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.gauge-wrapper {
  flex: 1;
  min-height: 0;
  position: relative;
}

.gauge-wrapper canvas {
  display: block;
}

.gauge-info {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 4px;
  padding: 4px 0;
}

.gauge-value {
  font-size: 22px;
  font-weight: 700;
  font-family: var(--font-mono);
  color: var(--blue-primary);
  text-shadow: 0 0 10px var(--blue-glow);
}

.gauge-unit {
  font-size: 12px;
  color: var(--text-muted);
}
</style>

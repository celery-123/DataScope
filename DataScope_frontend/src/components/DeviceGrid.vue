<template>
  <div class="card device-grid-card">
    <div class="card-title">设备状态</div>
    <div class="grid-wrapper" ref="wrapperRef">
      <canvas ref="canvasRef"></canvas>
    </div>
    <div class="grid-legend">
      <span class="legend-item"><span class="legend-dot normal"></span>正常</span>
      <span class="legend-item"><span class="legend-dot warning"></span>警告</span>
      <span class="legend-item"><span class="legend-dot fault"></span>故障</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted } from 'vue'
import type { DeviceStatus } from '../types'

const props = defineProps<{
  devices: DeviceStatus[]
}>()

const canvasRef = ref<HTMLCanvasElement | null>(null)
const wrapperRef = ref<HTMLDivElement | null>(null)

let animFrameId: number | null = null
let resizeObserver: ResizeObserver | null = null
let blinkPhase = 0 // 闪烁相位

const COLS = 6
const ROWS = 6
const CELL_GAP = 4

const STATUS_COLORS: Record<number, { normal: string; glow: string }> = {
  0: { normal: '#00ff88', glow: 'rgba(0,255,136,0.4)' },   // 正常-绿
  1: { normal: '#ffaa00', glow: 'rgba(255,170,0,0.4)' },    // 警告-黄
  2: { normal: '#ff4444', glow: 'rgba(255,68,68,0.4)' },    // 故障-红
}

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

  const cellW = (w - CELL_GAP * (COLS + 1)) / COLS
  const cellH = (h - CELL_GAP * (ROWS + 1)) / ROWS
  const dotR = Math.min(cellW, cellH) * 0.3

  for (let i = 0; i < props.devices.length; i++) {
    const device = props.devices[i]
    const col = i % COLS
    const row = Math.floor(i / COLS)
    const cx = CELL_GAP + col * (cellW + CELL_GAP) + cellW / 2
    const cy = CELL_GAP + row * (cellH + CELL_GAP) + cellH / 2

    const colors = STATUS_COLORS[device.status] || STATUS_COLORS[0]

    // 闪烁效果：警告和故障设备闪烁
    let alpha = 1
    if (device.status === 1) {
      alpha = 0.5 + 0.5 * Math.sin(blinkPhase * 3) // 慢闪
    } else if (device.status === 2) {
      alpha = 0.3 + 0.7 * Math.abs(Math.sin(blinkPhase * 6)) // 快闪
    }

    // 发光背景
    ctx.beginPath()
    ctx.arc(cx, cy, dotR + 4, 0, Math.PI * 2)
    ctx.fillStyle = colors.glow
    ctx.globalAlpha = alpha * 0.3
    ctx.fill()
    ctx.globalAlpha = 1

    // 状态灯
    ctx.beginPath()
    ctx.arc(cx, cy, dotR, 0, Math.PI * 2)
    ctx.fillStyle = colors.normal
    ctx.globalAlpha = alpha
    ctx.fill()
    ctx.globalAlpha = 1

    // 设备编号
    ctx.fillStyle = 'rgba(255,255,255,0.5)'
    ctx.font = `${Math.max(9, dotR * 0.55)}px Consolas, monospace`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'top'
    ctx.fillText(device.id, cx, cy + dotR + 3)
  }
}

function animationLoop() {
  blinkPhase += 0.016 // ~60fps
  draw()
  animFrameId = requestAnimationFrame(animationLoop)
}

watch(() => props.devices, () => {
  // 数据变化时会在下一帧重绘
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
.device-grid-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
}

.grid-wrapper {
  flex: 1;
  min-height: 0;
  position: relative;
}

.grid-wrapper canvas {
  display: block;
}

.grid-legend {
  display: flex;
  justify-content: center;
  gap: var(--gap-lg);
  padding-top: var(--gap-sm);
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: var(--text-muted);
}

.legend-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.legend-dot.normal { background: #00ff88; }
.legend-dot.warning { background: #ffaa00; }
.legend-dot.fault { background: #ff4444; }
</style>

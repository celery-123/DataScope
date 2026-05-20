// utils/canvasHelper.ts

/**
 * Canvas 工具函数库
 * 
 * 职责：
 * 1. 高清屏适配（devicePixelRatio）
 * 2. 离屏 Canvas 创建
 * 3. 通用绘制辅助方法
 */

// ==================== 高清适配 ====================

/**
 * 初始化 Canvas 高清适配
 * 根据 devicePixelRatio 调整 Canvas 尺寸和缩放
 * 
 * @returns 实际绘图尺寸 { width, height }（CSS 像素）
 */
export function setupHiDPI(
  canvas: HTMLCanvasElement,
  width: number,
  height: number
): { width: number; height: number } {
  const dpr = window.devicePixelRatio || 1
  canvas.width = width * dpr
  canvas.height = height * dpr
  canvas.style.width = `${width}px`
  canvas.style.height = `${height}px`

  const ctx = canvas.getContext('2d')!
  ctx.scale(dpr, dpr)

  return { width, height }
}

/**
 * 根据容器大小自动调整 Canvas 尺寸
 */
export function resizeCanvasToContainer(
  canvas: HTMLCanvasElement,
  container: HTMLElement
): { width: number; height: number } {
  const { width, height } = container.getBoundingClientRect()
  return setupHiDPI(canvas, Math.floor(width), Math.floor(height))
}

// ==================== 离屏 Canvas ====================

/**
 * 创建离屏 Canvas（用于缓存静态图形，如网格背景）
 */
export function createOffscreenCanvas(
  width: number,
  height: number
): { canvas: HTMLCanvasElement; ctx: CanvasRenderingContext2D } {
  const dpr = window.devicePixelRatio || 1
  const canvas = document.createElement('canvas')
  canvas.width = width * dpr
  canvas.height = height * dpr

  const ctx = canvas.getContext('2d')!
  ctx.scale(dpr, dpr)

  return { canvas, ctx }
}

// ==================== 绘制辅助 ====================

/**
 * 线性插值
 */
export function lerp(current: number, target: number, factor: number): number {
  return current + (target - current) * factor
}

/**
 * 限制数值范围
 */
export function clamp(value: number, min: number, max: number): number {
  return Math.min(Math.max(value, min), max)
}

/**
 * 将值映射到另一个范围
 */
export function mapRange(
  value: number,
  inMin: number,
  inMax: number,
  outMin: number,
  outMax: number
): number {
  return outMin + ((value - inMin) / (inMax - inMin)) * (outMax - outMin)
}

/**
 * 绘制圆角矩形
 */
export function roundRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
  radius: number
): void {
  ctx.beginPath()
  ctx.moveTo(x + radius, y)
  ctx.lineTo(x + width - radius, y)
  ctx.arcTo(x + width, y, x + width, y + radius, radius)
  ctx.lineTo(x + width, y + height - radius)
  ctx.arcTo(x + width, y + height, x + width - radius, y + height, radius)
  ctx.lineTo(x + radius, y + height)
  ctx.arcTo(x, y + height, x, y + height - radius, radius)
  ctx.lineTo(x, y + radius)
  ctx.arcTo(x, y, x + radius, y, radius)
  ctx.closePath()
}

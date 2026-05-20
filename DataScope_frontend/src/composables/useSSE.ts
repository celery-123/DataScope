// composables/useSSE.ts

import { ref, onUnmounted } from 'vue'
import type { MonitorData, AlarmRecord, ConnectedEvent } from '../types'

/**
 * SSE 连接管理 composable
 * 
 * 职责：
 * 1. 建立/断开 SSE 连接
 * 2. 自动重连（指数退避）
 * 3. 解析服务端推送的事件
 * 4. 维护连接状态和最新数据
 * 
 * 使用示例：
 * const { monitorData, connectionStatus, connect, disconnect } = useSSE()
 * connect()
 */

//  类型定义 

/** SSE 连接状态 */
export type ConnectionStatus = 'idle' | 'connecting' | 'connected' | 'disconnected' | 'error'

/** useSSE 配置选项 */
interface SSEOptions {
  /** 最大重连次数，默认 10 */
  maxReconnectAttempts?: number
  /** 初始重连延迟（毫秒），默认 1000 */
  initialReconnectDelay?: number
  /** 最大重连延迟（毫秒），默认 30000 */
  maxReconnectDelay?: number
}

//  工具函数 

/**
 * 从 localStorage 获取或生成客户端唯一标识
 * 持久化存储，避免页面刷新后丢失
 */
function getClientId(): string {
  const KEY = 'datascope_client_id'
  let clientId = localStorage.getItem(KEY)
  if (!clientId) {
    clientId = crypto.randomUUID()
    localStorage.setItem(KEY, clientId)
  }
  return clientId
}

//  Composable 

export function useSSE(options: SSEOptions = {}) {
  const {
    maxReconnectAttempts = 10,
    initialReconnectDelay = 1000,
    maxReconnectDelay = 30000,
  } = options

  //  响应式状态 

  /** 最新一条完整的监控数据 */
  const monitorData = ref<MonitorData | null>(null)

  /** SSE 连接状态 */
  const connectionStatus = ref<ConnectionStatus>('idle')

  /** 最近 100 条实时告警（用于告警列表顶部展示） */
  const recentAlarms = ref<AlarmRecord[]>([])

  /** 当前重连次数 */
  const reconnectAttempts = ref(0)

  /** 错误信息 */
  const errorMessage = ref('')

  //  内部状态 

  let eventSource: EventSource | null = null
  let reconnectTimer: ReturnType<typeof setTimeout> | null = null
  const clientId = getClientId()
  const sseUrl = `/api/monitor/stream?clientId=${clientId}`

  //  核心方法 

  /**
   * 建立 SSE 连接
   */
  function connect() {
    // 如果已经连接或正在连接，先断开
    if (eventSource) {
      disconnect()
    }

    connectionStatus.value = 'connecting'
    errorMessage.value = ''

    try {
      eventSource = new EventSource(sseUrl)

      // 监听连接成功事件
      eventSource.addEventListener('connected', handleConnected)

      // 监听监控数据事件
      eventSource.addEventListener('monitorData', handleMonitorData)

      // 通用消息监听（兜底）
      eventSource.onmessage = handleMessage

      // 连接错误处理
      eventSource.onerror = handleError
    } catch (e) {
      connectionStatus.value = 'error'
      errorMessage.value = '创建 SSE 连接失败'
      console.error('SSE 连接创建失败:', e)
    }
  }

  /**
   * 断开 SSE 连接
   */
  function disconnect() {
    // 清除重连定时器
    if (reconnectTimer) {
      clearTimeout(reconnectTimer)
      reconnectTimer = null
    }

    // 关闭连接
    if (eventSource) {
      eventSource.close()
      eventSource = null
    }

    connectionStatus.value = 'disconnected'
    reconnectAttempts.value = 0
  }

  //  事件处理器 

  /**
   * 处理 connected 事件
   */
  function handleConnected(event: MessageEvent) {
    connectionStatus.value = 'connected'
    reconnectAttempts.value = 0
    errorMessage.value = ''

    try {
      const data: ConnectedEvent = JSON.parse(event.data)
      console.log(`SSE 连接成功，clientId: ${data.clientId}`)
    } catch {
      console.log('SSE 连接成功')
    }
  }

  /**
   * 处理 monitorData 事件
   */
  function handleMonitorData(event: MessageEvent) {
    try {
      const data: MonitorData = JSON.parse(event.data)

      // 更新最新数据
      monitorData.value = data

      // 如果有新告警，添加到列表顶部
      if (data.newAlarm) {
        recentAlarms.value.unshift(data.newAlarm)
        // 只保留最近 100 条
        if (recentAlarms.value.length > 100) {
          recentAlarms.value.pop()
        }
      }
    } catch (e) {
      console.error('解析 MonitorData 失败:', e, event.data)
    }
  }

  /**
   * 处理通用消息（兜底逻辑）
   */
  function handleMessage(event: MessageEvent) {
    // 如果没有事件类型，尝试解析为 MonitorData
    if (!event.type || event.type === 'message') {
      try {
        const data: MonitorData = JSON.parse(event.data)
        monitorData.value = data
      } catch {
        // 忽略无法解析的消息
      }
    }
  }

  /**
   * 处理连接错误
   */
  function handleError() {
    // 关闭当前连接
    if (eventSource) {
      eventSource.close()
      eventSource = null
    }

    connectionStatus.value = 'error'

    // 尝试重连
    scheduleReconnect()
  }

  //  重连逻辑 

  /**
   * 指数退避重连
   */
  function scheduleReconnect() {
    if (reconnectAttempts.value >= maxReconnectAttempts) {
      connectionStatus.value = 'disconnected'
      errorMessage.value = `已重连 ${maxReconnectAttempts} 次均失败，请检查网络或刷新页面`
      console.error('SSE 重连次数已达上限')
      return
    }

    // 指数退避：1s → 2s → 4s → 8s → ... → 30s（上限）
    const delay = Math.min(
      initialReconnectDelay * Math.pow(2, reconnectAttempts.value),
      maxReconnectDelay
    )

    reconnectAttempts.value++
    errorMessage.value = `连接断开，将在 ${Math.round(delay / 1000)} 秒后重连（第 ${reconnectAttempts.value} 次）`

    console.log(`SSE 重连计划：${delay}ms 后执行第 ${reconnectAttempts.value} 次重连`)

    reconnectTimer = setTimeout(() => {
      connect()
    }, delay)
  }

  //  生命周期 

  /** 组件卸载时自动断开连接 */
  onUnmounted(() => {
    disconnect()
  })

  //  导出 

  return {
    // 状态
    monitorData,
    connectionStatus,
    recentAlarms,
    reconnectAttempts,
    errorMessage,

    // 方法
    connect,
    disconnect,
  }
}
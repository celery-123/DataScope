// utils/request.ts

/**
 * 轻量级 HTTP 请求封装
 * 基于原生 fetch，提供统一的错误处理、超时控制和 JSON 解析
 */


const BASE_URL = ''

/** 默认超时时间（毫秒） */
const DEFAULT_TIMEOUT = 10000


interface RequestOptions {
  /** 请求超时时间（毫秒），默认 10000 */
  timeout?: number
  /** 请求头 */
  headers?: Record<string, string>
}

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}


/**
 * 带超时的 fetch
 */
async function fetchWithTimeout(
  url: string,
  options: RequestInit & { timeout?: number }
): Promise<Response> {
  const { timeout = DEFAULT_TIMEOUT, ...fetchOptions } = options

  const controller = new AbortController()
  const timeoutId = setTimeout(() => controller.abort(), timeout)

  try {
    const response = await fetch(url, {
      ...fetchOptions,
      signal: controller.signal,
    })
    return response
  } finally {
    clearTimeout(timeoutId)
  }
}

/**
 * 构建完整的请求 URL
 */
function buildUrl(path: string, params?: Record<string, any>): string {
  const baseUrl = BASE_URL || window.location.origin
  const url = new URL(path, baseUrl)

  if (params) {
    Object.entries(params).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        url.searchParams.append(key, String(value))
      }
    })
  }

  return url.toString()
}


/**
 * GET 请求
 * 
 * @example
 * const res = await get<PageResult<AlarmRecord>>('/api/alarms', { page: 1, size: 50 })
 */
async function get<T>(
  path: string,
  params?: Record<string, any>,
  options?: RequestOptions
): Promise<T> {
  const url = buildUrl(path, params)

  const response = await fetchWithTimeout(url, {
    method: 'GET',
    headers: {
      'Content-Type': 'application/json',
      ...options?.headers,
    },
    timeout: options?.timeout,
  })

  return handleResponse<T>(response)
}

/**
 * POST 请求
 *
 * @example
 * const res = await post<User>('/api/login', { username: 'admin', password: '123' })
 */
async function post<T>(
  path: string,
  body?: any,
  options?: RequestOptions
): Promise<T> {
  const url = buildUrl(path)

  const response = await fetchWithTimeout(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...options?.headers,
    },
    body: body ? JSON.stringify(body) : undefined,
    timeout: options?.timeout,
  })

  return handleResponse<T>(response)
}

// ==================== 响应处理 ====================

/**
 * 统一处理响应
 * 1. 检查 HTTP 状态码
 * 2. 解析 JSON
 * 3. 检查业务状态码
 * 4. 返回数据
 */
async function handleResponse<T>(response: Response): Promise<T> {
  // HTTP 状态码检查
  if (!response.ok) {
    const errorText = await response.text().catch(() => '')
    throw new RequestError(
      `HTTP ${response.status}: ${response.statusText}`,
      response.status,
      errorText
    )
  }

  // 解析 JSON 响应体
  let json: ApiResponse<T>
  try {
    json = await response.json()
  } catch {
    throw new RequestError('响应数据不是有效的 JSON 格式', response.status)
  }

  // 业务状态码检查
  if (json.code !== 200) {
    throw new RequestError(
      json.message || '请求失败',
      json.code,
      JSON.stringify(json.data)
    )
  }

  return json.data
}

// ==================== 错误类 ====================

/**
 * 自定义请求错误
 */
export class RequestError extends Error {
  /** HTTP 状态码或业务状态码 */
  code: number
  /** 错误详情 */
  detail: string

  constructor(message: string, code: number = 0, detail: string = '') {
    super(message)
    this.name = 'RequestError'
    this.code = code
    this.detail = detail
  }
}

// ==================== 判断是否为请求错误 ====================

/**
 * 判断错误是否由本封装抛出
 */
export function isRequestError(error: unknown): error is RequestError {
  return error instanceof RequestError
}

// ==================== 导出 ====================

export { get, post, BASE_URL }
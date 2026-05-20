export interface ConnectedEvent{
  clientId:string
  message:string
}

// 波形图数据
export interface DataPoint{
  time:number
  value:number
}

//设备状态
export interface DeviceStatus{
  id:string
  name:string
  status: 0|1|2 // 0-正常 1-警告 2-故障
}

//告警记录
export interface AlarmRecord{
  id:string
  deviceId:string
  deviceName:string
  level:1|2|3 // 1-普通 2-严重 3-紧急
  content:string
  value:number
  unit:string
  time:string 
}

//sse推送的主数据包
export interface MonitorData{
  totalDevices:number
  onlineCount:number
  alarmCount:number
  todayOutput:number
  currentTemperature:number
  currentPressure:number
  temperatureHistory:DataPoint[]
  devices:DeviceStatus[]
  areaOutput: Record<string, number>
  newAlarm: AlarmRecord | null
  timestamp: number
}

/** 统一 API 响应外壳 */
export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

/** 分页查询结果 */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
  hasMore: boolean // 后端 PageResult.java 中有 getHasMore()
}
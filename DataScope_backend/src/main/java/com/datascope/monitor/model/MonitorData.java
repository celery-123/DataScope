package com.datascope.monitor.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * SSE 推送的主数据包
 * 每秒向后端所有连接的客户端广播一次
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MonitorData {

    // ==================== 指标卡片数据 ====================

    /** 设备总数（固定360） */
    private int totalDevices;

    /** 当前在线设备数（355-360波动） */
    private int onlineCount;

    /** 当前活跃告警数（0-10波动） */
    private int alarmCount;

    /** 今日累计产量（持续累加） */
    private int todayOutput;

    // ==================== 实时图表数据 ====================

    /** 当前温度值，用于仪表盘显示（范围 0-150°C） */
    private double currentTemperature;

    /** 当前压力值，用于仪表盘显示（范围 0-100 MPa） */
    private double currentPressure;

    /** 温度波形图数据（最近60秒的历史点） */
    private List<DataPoint> temperatureHistory;

    // ==================== 设备与区域数据 ====================

    /** 36台设备的实时状态列表 */
    private List<DeviceStatus> devices;

    /** 各区域今日产量，用于柱状图 */
    private Map<String, Integer> areaOutput;

    // ==================== 告警 ====================

    /** 新触发的告警（无新告警时为 null） */
    private AlarmRecord newAlarm;

    // ==================== 元数据 ====================

    /** 数据生成时间戳（毫秒） */
    private long timestamp;
}

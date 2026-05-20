package com.datascope.monitor.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 告警记录
 * 用于告警列表（虚拟列表展示，最高10万条）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AlarmRecord {
    /** 告警唯一ID，自增 */
    private long id;

    /** 触发告警的设备编号 */
    private String deviceId;

    /** 触发告警的设备名称 */
    private String deviceName;

    /**
     * 告警等级
     * 1 - 普通（蓝色标识）
     * 2 - 严重（橙色标识）
     * 3 - 紧急（红色标识）
     */
    private int level;

    /** 告警内容描述 */
    private String content;

    /** 触发时的数值 */
    private double value;

    /** 数值单位，如 "°C"、"MPa" */
    private String unit;

    /** 告警产生时间 */
    private LocalDateTime time;
}
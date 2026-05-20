package com.datascope.monitor.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单台设备状态
 * 用于设备状态网格（6×6=36台设备）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DeviceStatus {
    /** 设备编号，如 D01, D02 ... D36 */
    private String id;

    /** 设备名称，如 "设备01" */
    private String name;

    /**
     * 设备状态
     * 0 - 正常（绿色）
     * 1 - 警告（黄色闪烁）
     * 2 - 故障（红色快速闪烁）
     */
    private int status;
}
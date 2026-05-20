package com.datascope.monitor.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 波形图单个数据点
 * 60个点组成完整的60秒滑动窗口
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class DataPoint {
    /** 数据产生时间（毫秒时间戳） */
    private long time;

    /** 该时间点的温度值 */
    private double value;
}
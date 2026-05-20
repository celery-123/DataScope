package com.datascope.monitor.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页查询结果
 * 用于告警历史分页接口
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PageResult<T> {

    /** 当前页数据列表 */
    private List<T> list;

    /** 数据总条数 */
    private long total;

    /** 当前页码（从1开始） */
    private int page;

    /** 每页条数 */
    private int size;

    /** 总页数 */
    public int getTotalPages() {
        return (int) Math.ceil((double) total / size);
    }

    /** 是否有下一页 */
    public boolean isHasMore() {
        return page < getTotalPages();
    }
}

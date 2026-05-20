package com.datascope.monitor.controller;

import com.datascope.monitor.model.AlarmRecord;
import com.datascope.monitor.model.ApiResponse;
import com.datascope.monitor.model.PageResult;
import com.datascope.monitor.service.DataSimulatorService;
import com.datascope.monitor.service.SseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.UUID;

/**
 * 监控大屏接口控制器
 *
 * 提供三个接口：
 * 1. SSE 实时数据流 — GET /api/monitor/stream
 * 2. 告警历史分页查询 — GET /api/alarms
 * 3. 服务状态查询 — GET /api/monitor/status
 */
@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class MonitorController {

    @Autowired
    private SseService sseService;

    @Autowired
    private DataSimulatorService dataSimulatorService;

    /**
     * SSE 端点 — 建立实时数据流连接
     *
     * 前端调用示例：
     * const eventSource = new EventSource('http://localhost:8080/api/monitor/stream?clientId=xxx')
     *
     * 返回的事件类型：
     * - connected：连接成功确认
     * - monitorData：每秒推送的监控数据包
     *
     * @param clientId 客户端唯一标识（可选，不传则服务端自动生成 UUID）
     * @return SseEmitter 实例，Spring 会自动处理长连接
     */
    @GetMapping(value = "/monitor/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(
            @RequestParam(required = false, defaultValue = "") String clientId) {

        // 如果前端没有传 clientId，服务端自动生成
        if (clientId == null || clientId.isEmpty()) {
            clientId = UUID.randomUUID().toString();
        }

        return sseService.createEmitter(clientId);
    }

    /**
     * 分页查询历史告警
     *
     * 前端调用示例：
     * fetch('/api/alarms?page=1&size=50&level=0')
     *   .then(res => res.json())
     *   .then(data => { ... })
     *
     * @param page  页码（从1开始），默认1
     * @param size  每页条数，默认50
     * @param level 告警等级筛选：0-全部 1-普通 2-严重 3-紧急，默认0
     * @return 统一响应格式，包含分页数据和分页信息
     */
    @GetMapping("/alarms")
    public ApiResponse<PageResult<AlarmRecord>> getAlarms(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(defaultValue = "0") int level) {

        // 参数校验
        if (page < 1) {
            page = 1;
        }
        if (size < 1 || size > 100) {
            size = 50;
        }
        if (level < 0 || level > 3) {
            level = 0;
        }

        PageResult<AlarmRecord> result = dataSimulatorService.queryAlarms(page, size, level);
        return ApiResponse.success(result);
    }

    /**
     * 获取服务运行状态（调试用）
     *
     * 前端调用示例：
     * fetch('/api/monitor/status')
     *   .then(res => res.json())
     *   .then(data => console.log(data))
     *
     * @return 包含当前连接数、客户端列表等状态信息
     */
    @GetMapping("/monitor/status")
    public ApiResponse<Map<String, Object>> getStatus() {
        Map<String, Object> statusInfo = Map.of(
                "clientCount", sseService.getClientCount(),
                "clientIds", sseService.getClientIds(),
                "timestamp", System.currentTimeMillis()
        );
        return ApiResponse.success(statusInfo);
    }
}
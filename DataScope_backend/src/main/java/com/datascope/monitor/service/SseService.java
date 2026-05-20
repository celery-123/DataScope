package com.datascope.monitor.service;

import com.datascope.monitor.model.MonitorData;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE 连接管理服务
 * 负责管理所有客户端的 SseEmitter 连接，并广播监控数据
 */
@Service
public class SseService {

    private static final Logger log = LoggerFactory.getLogger(SseService.class);

    /** 存储所有连接的客户端（线程安全） */
    private final ConcurrentHashMap<String, SseEmitter> clients = new ConcurrentHashMap<>();

    /** JSON 序列化工具，配置了 LocalDateTime 支持 */
    private final Gson gson = new GsonBuilder()
            .registerTypeAdapter(LocalDateTime.class, (com.google.gson.JsonSerializer<LocalDateTime>) (localDateTime, type, context) -> {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                return new com.google.gson.JsonPrimitive(localDateTime.format(formatter));
            })
            .create();

    /** SSE 超时时间：30分钟（大屏需要长时间展示） */
    private static final long SSE_TIMEOUT = 30 * 60 * 1000L;

    /**
     * 创建新的 SSE 连接
     * @param clientId 客户端唯一标识（前端生成 UUID）
     * @return SseEmitter 实例
     */
    public SseEmitter createEmitter(String clientId) {
        // 如果该 clientId 已经存在连接，先关闭旧的
        SseEmitter oldEmitter = clients.get(clientId);
        if (oldEmitter != null) {
            try {
                oldEmitter.complete();
            } catch (Exception ignored) {
            }
            clients.remove(clientId);
        }

        // 创建新的 SseEmitter，超时时间30分钟
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);

        // 注册完成回调：客户端主动断开时触发
        emitter.onCompletion(() -> {
            clients.remove(clientId);
            log.info("SSE 连接完成并移除: {}，当前连接数: {}", clientId, clients.size());
        });

        // 注册超时回调：超过30分钟无活动触发
        emitter.onTimeout(() -> {
            clients.remove(clientId);
            log.info("SSE 连接超时并移除: {}，当前连接数: {}", clientId, clients.size());
        });

        // 注册错误回调：网络异常等触发
        emitter.onError(throwable -> {
            clients.remove(clientId);
            log.warn("SSE 连接异常并移除: {}，原因: {}，当前连接数: {}",
                    clientId, throwable.getMessage(), clients.size());
        });

        // 存入连接池
        clients.put(clientId, emitter);

        // 立即发送一条连接成功事件，让前端确认连接已建立
        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("{\"clientId\":\"" + clientId + "\",\"message\":\"连接成功\"}"));
        } catch (IOException e) {
            clients.remove(clientId);
            log.error("发送连接确认失败: {}", clientId, e);
        }

        log.info("新的 SSE 连接建立: {}，当前连接数: {}", clientId, clients.size());
        return emitter;
    }

    /**
     * 向所有客户端广播监控数据
     * @param data 监控数据
     */
    public void broadcast(MonitorData data) {
        String json = gson.toJson(data);
        List<String> deadClients = new ArrayList<>();

        for (Map.Entry<String, SseEmitter> entry : clients.entrySet()) {
            String clientId = entry.getKey();
            SseEmitter emitter = entry.getValue();

            try {
                emitter.send(SseEmitter.event()
                        .name("monitorData")    // 事件名称，前端通过 addEventListener 监听
                        .data(json));           // JSON 数据
            } catch (IOException e) {
                // 发送失败，标记为死连接
                deadClients.add(clientId);
                log.warn("向客户端 {} 发送数据失败，标记为断开: {}", clientId, e.getMessage());
            }
        }

        // 清理已断开的连接
        for (String deadId : deadClients) {
            SseEmitter deadEmitter = clients.remove(deadId);
            if (deadEmitter != null) {
                try {
                    deadEmitter.complete();
                } catch (Exception ignored) {
                }
            }
        }

        if (!deadClients.isEmpty()) {
            log.info("清理了 {} 个死连接，当前连接数: {}", deadClients.size(), clients.size());
        }
    }

    /**
     * 向指定客户端发送数据
     * @param clientId 客户端ID
     * @param data 监控数据
     */
    public void sendToClient(String clientId, MonitorData data) {
        SseEmitter emitter = clients.get(clientId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name("monitorData")
                        .data(gson.toJson(data)));
            } catch (IOException e) {
                clients.remove(clientId);
                log.warn("向客户端 {} 单发数据失败: {}", clientId, e.getMessage());
            }
        }
    }

    /**
     * 发送心跳包（可选，防止连接因长时间无数据而超时）
     * 建议每30秒调用一次
     */
    public void sendHeartbeat() {
        List<String> deadClients = new ArrayList<>();

        for (Map.Entry<String, SseEmitter> entry : clients.entrySet()) {
            String clientId = entry.getKey();
            SseEmitter emitter = entry.getValue();

            try {
                emitter.send(SseEmitter.event()
                        .name("heartbeat")
                        .data("{}"));
            } catch (IOException e) {
                deadClients.add(clientId);
            }
        }

        // 清理死连接
        deadClients.forEach(id -> {
            SseEmitter dead = clients.remove(id);
            if (dead != null) {
                try { dead.complete(); } catch (Exception ignored) {}
            }
        });
    }

    /**
     * 根据 clientId 主动断开某个客户端
     * @param clientId 客户端ID
     */
    public void disconnect(String clientId) {
        SseEmitter emitter = clients.remove(clientId);
        if (emitter != null) {
            try {
                emitter.complete();
            } catch (Exception ignored) {
            }
            log.info("主动断开客户端: {}", clientId);
        }
    }

    /**
     * 获取当前连接数
     * @return 当前连接的客户端数量
     */
    public int getClientCount() {
        return clients.size();
    }

    /**
     * 获取所有连接的客户端ID列表（调试用）
     */
    public List<String> getClientIds() {
        return new ArrayList<>(clients.keySet());
    }

    /**
     * 判断某个客户端是否在线
     * @param clientId 客户端ID
     */
    public boolean isOnline(String clientId) {
        return clients.containsKey(clientId);
    }
}
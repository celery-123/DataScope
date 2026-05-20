package com.datascope.monitor.service;

import com.datascope.monitor.model.*;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class DataSimulatorService {
    @Autowired
    private SseService sseService;

    private final Random random = new Random();

    //36台设备状态(内存常驻）
    private final List<DeviceStatus> devices=new ArrayList<>(36);
    //温度波动历史
    private final Deque<DataPoint> temperatureHistory=new ConcurrentLinkedDeque<>();
    //今日产量
    private int todayOutput=0;
    //区域产量
    private final Map<String, Integer> areaOutput=new LinkedHashMap<>();
    //告警历史列表
    private final List<AlarmRecord> alarmHistory =new ArrayList<>();
    //告警ID自增
    private long alarmIdCounter=1;

    // ==================== 初始化 ====================

    @PostConstruct
    public void init() {
        initDevices();
        initAreaOutput();
        initTemperatureHistory();
        generateHistoryAlarms();
    }

    /** 初始化36台设备，全部正常 */
    private void initDevices() {
        for (int i = 1; i <= 36; i++) {
            devices.add(new DeviceStatus(
                    String.format("D%02d", i),
                    "设备" + i,
                    0  // 0-正常
            ));
        }
    }

    /** 初始化5个区域产量为0 */
    private void initAreaOutput() {
        areaOutput.put("A区", 0);
        areaOutput.put("B区", 0);
        areaOutput.put("C区", 0);
        areaOutput.put("D区", 0);
        areaOutput.put("E区", 0);
    }

    /** 初始化波形图：填满60个点（从当前时间往前推60秒） */
    private void initTemperatureHistory() {
        long now = System.currentTimeMillis();
        for (int i = 59; i >= 0; i--) {
            temperatureHistory.addLast(new DataPoint(
                    now - i * 1000L,
                    60 + random.nextGaussian() * 10
            ));
        }
    }

    /** 预生成10万条历史告警 */
    private void generateHistoryAlarms() {
        String[] contents = {"温度过高", "压力异常", "电压不稳", "转速异常", "振动超标", "流量过低"};
        String[] units = {"°C", "MPa", "V", "rpm", "mm/s", "L/min"};

        for (int i = 0; i < 100_000; i++) {
            int deviceIndex = random.nextInt(36);
            AlarmRecord alarm = new AlarmRecord();
            alarm.setId(alarmIdCounter++);
            alarm.setDeviceId(devices.get(deviceIndex).getId());
            alarm.setDeviceName(devices.get(deviceIndex).getName());
            alarm.setLevel(random.nextInt(3) + 1);
            alarm.setContent(contents[random.nextInt(contents.length)]);
            alarm.setValue(Math.round((50 + random.nextDouble() * 100) * 10.0) / 10.0);
            alarm.setUnit(units[random.nextInt(units.length)]);
            alarm.setTime(LocalDateTime.now().minusSeconds(i * 30L + random.nextInt(30)));
            alarmHistory.add(alarm);
        }
    }


    // ==================== 核心：每秒生成并广播 ====================

    @Scheduled(fixedRate = 1000)
    public void generateAndBroadcast() {
        MonitorData data = new MonitorData();

        // --- 1. 指标卡片数据 ---
        data.setTotalDevices(360);
        data.setOnlineCount(355 + random.nextInt(6));  // 355-360
        data.setAlarmCount(Math.max(0, Math.min(10,
                (int) (random.nextGaussian() * 1.5 + 2)
        )));
        data.setTodayOutput(todayOutput += random.nextInt(10) + 5);

        // --- 2. 温度 & 压力 ---
        double temperature = 60 + random.nextGaussian() * 10;
        temperature = Math.max(0, Math.min(150, temperature));
        data.setCurrentTemperature(temperature);

        double pressure = 50 + random.nextGaussian() * 15;
        pressure = Math.max(0, Math.min(100, pressure));
        data.setCurrentPressure(pressure);

        // --- 3. 温度波形 ---
        DataPoint point = new DataPoint(System.currentTimeMillis(), temperature);
        temperatureHistory.addLast(point);
        if (temperatureHistory.size() > 60) {
            temperatureHistory.removeFirst();
        }
        data.setTemperatureHistory(new ArrayList<>(temperatureHistory));

        // --- 4. 设备状态（20%概率随机切换2-3台设备） ---
        if (random.nextInt(5) == 0) {
            shuffleDevices();
        }
        // 深拷贝，避免前端收到的是引用
        List<DeviceStatus> snapshot = new ArrayList<>();
        for (DeviceStatus d : devices) {
            snapshot.add(new DeviceStatus(d.getId(), d.getName(), d.getStatus()));
        }
        data.setDevices(snapshot);

        // --- 5. 区域产量 ---
        for (String area : areaOutput.keySet()) {
            areaOutput.merge(area, random.nextInt(5), Integer::sum);
        }
        data.setAreaOutput(new LinkedHashMap<>(areaOutput));

        // --- 6. 告警（5%概率产生新告警） ---
        if (random.nextInt(20) == 0) {
            AlarmRecord alarm = generateAlarm();
            data.setNewAlarm(alarm);
            alarmHistory.add(0, alarm);  // 最新告警放最前面
        } else {
            data.setNewAlarm(null);
        }

        // --- 7. 时间戳 ---
        data.setTimestamp(System.currentTimeMillis());

        // --- 8. 广播 ---
        sseService.broadcast(data);
    }


    // ==================== 辅助方法 ====================

    /** 随机切换2-3台设备状态 */
    private void shuffleDevices() {
        int count = random.nextInt(3) + 1;
        for (int i = 0; i < count; i++) {
            int idx = random.nextInt(36);
            int newStatus = random.nextInt(3);
            devices.get(idx).setStatus(newStatus);
        }
    }

    /** 生成一条新告警 */
    private AlarmRecord generateAlarm() {
        String[] contents = {"温度过高", "压力异常", "电压不稳", "转速异常", "振动超标", "流量过低"};
        String[] units = {"°C", "MPa", "V", "rpm", "mm/s", "L/min"};
        int deviceIndex = random.nextInt(36);

        AlarmRecord alarm = new AlarmRecord();
        alarm.setId(alarmIdCounter++);
        alarm.setDeviceId(devices.get(deviceIndex).getId());
        alarm.setDeviceName(devices.get(deviceIndex).getName());
        alarm.setLevel(random.nextInt(3) + 1);
        alarm.setContent(contents[random.nextInt(contents.length)]);
        alarm.setValue(Math.round((50 + random.nextDouble() * 100) * 10.0) / 10.0);
        alarm.setUnit(units[random.nextInt(units.length)]);
        alarm.setTime(LocalDateTime.now());
        return alarm;
    }


    // ==================== 供 Controller 调用的查询方法 ====================

    /**
     * 分页查询历史告警
     * @param page  页码（从1开始）
     * @param size  每页条数
     * @param level 告警等级筛选（0表示全部）
     */
    public PageResult<AlarmRecord> queryAlarms(int page, int size, int level) {
        // 筛选
        List<AlarmRecord> filtered = alarmHistory;
        if (level > 0) {
            final int targetLevel = level;
            filtered = alarmHistory.stream()
                    .filter(a -> a.getLevel() == targetLevel)
                    .toList();
        }

        // 分页切片
        int total = filtered.size();
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, total);

        if (fromIndex >= total) {
            return new PageResult<>(List.of(), total, page, size);
        }

        List<AlarmRecord> pageData = filtered.subList(fromIndex, toIndex);
        return new PageResult<>(pageData, total, page, size);
    }

    /** 获取当前连接数（调试用） */
    public int getClientCount() {
        return sseService.getClientCount();
    }
}

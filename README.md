# DataScope - 工业设备实时监控大屏系统

基于 **Vue 3 + Spring Boot** 的工业设备实时监控大屏系统，采用 **Server-Sent Events (SSE)** 实现后端实时推送，前端使用 **Canvas 自绘图表** 呈现高性能可视化效果。

## 技术栈

### 前端
- **Vue 3** - 渐进式 JavaScript 框架
- **TypeScript** - 类型安全
- **Vite** - 下一代前端构建工具
- **Canvas API** - 高性能图表自绘

### 后端
- **Spring Boot 3.2.6** - 主流 Java Web 框架
- **Java 21** - 最新 LTS 版本
- **SSE (Server-Sent Events)** - 实时数据推送
- **Maven** - 项目构建与依赖管理

## 项目结构

```
HyperVue/
├── DataScope_frontend/          # 前端项目 (Vue 3 + TypeScript)
│   ├── src/
│   │   ├── components/          # Vue 组件
│   │   │   ├── GaugeChart.vue   # 仪表盘组件
│   │   │   ├── WaveformChart.vue # 波形图组件
│   │   │   ├── BarChart.vue     # 柱状图组件
│   │   │   └── ConnectionStatus.vue # 连接状态组件
│   │   ├── composables/         # Vue Composables
│   │   │   ├── useSSE.ts        # SSE 连接管理 (指数退避重连)
│   │   │   └── useVirtualList.ts # 虚拟列表
│   │   ├── utils/
│   │   │   ├── canvasHelper.ts  # Canvas 工具函数
│   │   │   └── request.ts       # HTTP 请求封装
│   │   ├── types/
│   │   │   └── index.ts         # TypeScript 类型定义
│   │   ├── App.vue
│   │   └── main.ts
│   └── package.json
│
├── DataScope_backend/           # 后端项目 (Spring Boot)
│   ├── src/main/java/com/datascope/monitor/
│   │   ├── controller/          # REST API 控制器
│   │   │   └── MonitorController.java
│   │   ├── service/             # 业务逻辑层
│   │   │   ├── SseService.java       # SSE 连接管理
│   │   │   └── DataSimulatorService.java # 数据模拟
│   │   └── model/               # 数据模型
│   └── pom.xml
│
└── README.md
```

## 快速启动

### 前置条件

- Node.js 18+
- JDK 21+
- Maven 3.8+

### 1. 启动后端

```bash
cd DataScope_backend

# 编译并运行
mvn spring-boot:run

# 或打包后运行
mvn clean package
java -jar target/DataScope_backend-0.0.1-SNAPSHOT.jar
```

后端启动后运行在 `http://localhost:8080`

### 2. 启动前端

```bash
cd DataScope_frontend

# 安装依赖
pnpm install

# 开发模式
pnpm dev
```

前端启动后运行在 `http://localhost:5173`

> 前端 Vite 配置了代理，`/api` 请求会自动转发到后端 `8080` 端口。

## 数据模拟

后端 `DataSimulatorService` 使用 `@Scheduled` 定时任务每秒生成模拟数据：

### 初始化阶段 (`@PostConstruct`)

| 数据 | 说明 |
|-----|------|
| 36 台设备 | 全部初始化为正常状态 (status=0) |
| 5 个区域 | A/B/C/D/E 区，初始产量为 0 |
| 温度历史 | 预填充 60 个数据点（最近 60 秒） |
| 告警历史 | 预生成 10 万条历史告警记录 |

### 运行时 (`@Scheduled(fixedRate = 1000)`)

每秒生成并广播完整快照：

1. **指标卡片** - 总设备数(360)、在线数(355-360)、告警数、今日产量
2. **温度/压力** - 使用 `random.nextGaussian()` 生成正态分布随机值
3. **温度波形** - 追加新数据点，超出 60 点自动淘汰旧数据
4. **设备状态** - 每秒 20% 概率随机切换 1-3 台设备状态
5. **区域产量** - 每区每秒随机增加 0-4 单位
6. **告警** - 每秒 5% 概率生成新告警（6 种类型 × 3 级严重度）

### 告警类型

```
温度过高 | 压力异常 | 电压不稳 | 转速异常 | 振动超标 | 流量过低
单位: °C | MPa | V | rpm | mm/s | L/min
```

### 关键设计

- **ConcurrentLinkedDeque** - 温度历史队列，线程安全且高效
- **深拷贝 (snapshot)** - 设备列表每次深拷贝，避免前端收到引用
- **LinkedHashMap** - 区域产量保持插入顺序

## 核心功能

### 1. SSE 实时推送

后端使用 Spring 的 `SseEmitter` 实现 Server-Sent Events，每秒向所有连接的客户端推送设备监控数据：

- 指数退避重连策略（1s → 2s → 4s → ... → 30s 上限）
- 最大重试次数限制（10 次）
- 连接成功自动重置计数器

### 2. Canvas 高性能图表

前端使用 Canvas API 自绘图表，相比第三方图表库具有更高的定制性和性能：

| 图表类型 | 特性 |
|---------|------|
| **仪表盘** | 发光效果、颜色分段、lerp 平滑动画 |
| **波形图** | 离屏 Canvas 缓存、30fps 限制 |
| **柱状图** | 响应式适配、入场动画 |

### 3. 性能优化

- **HiDPI 适配**：`devicePixelRatio` 支持高清屏
- **离屏缓存**：静态元素只绘制一次
- **FPS 限制**：波形图 30fps，仪表盘 60fps
- **lerp 插值**：数据变化时平滑过渡动画

## API 接口

| 接口 | 方法 | 说明 |
|-----|------|------|
| `/api/monitor/stream` | GET | SSE 实时数据流 |
| `/api/alarms` | GET | 告警列表 |
| `/api/monitor/status` | GET | 监控状态 |

## 许可证

MIT License

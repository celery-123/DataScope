# DataScope - Industrial Equipment Real-Time Monitoring Dashboard System

An industrial equipment real-time monitoring dashboard system based on **Vue 3 + Spring Boot**, utilizing **Server-Sent Events (SSE)** for backend real-time push and **Canvas self-rendered charts** for high-performance visualization.

## Tech Stack

### Frontend

- **Vue 3** - Progressive JavaScript framework
- **TypeScript** - Type safety
- **Vite** - Next-generation frontend build tool
- **Canvas API** - High-performance self-rendered charts

### Backend

- **Spring Boot 3.2.6** - Mainstream Java web framework
- **Java 21** - Latest LTS version
- **SSE (Server-Sent Events)** - Real-time data push
- **Maven** - Project build and dependency management

## Project Structure

```
HyperVue/
├── DataScope_frontend/          # Frontend project (Vue 3 + TypeScript)
│   ├── src/
│   │   ├── components/          # Vue components
│   │   │   ├── GaugeChart.vue   # Gauge chart component
│   │   │   ├── WaveformChart.vue # Waveform chart component
│   │   │   ├── BarChart.vue     # Bar chart component
│   │   │   └── ConnectionStatus.vue # Connection status component
│   │   ├── composables/         # Vue composables
│   │   │   ├── useSSE.ts        # SSE connection management (exponential backoff reconnect)
│   │   │   └── useVirtualList.ts # Virtual list
│   │   ├── utils/
│   │   │   ├── canvasHelper.ts  # Canvas utility functions
│   │   │   └── request.ts       # HTTP request wrapper
│   │   ├── types/
│   │   │   └── index.ts         # TypeScript type definitions
│   │   ├── App.vue
│   │   └── main.ts
│   └── package.json
│
├── DataScope_backend/           # Backend project (Spring Boot)
│   ├── src/main/java/com/datascope/monitor/
│   │   ├── controller/          # REST API controllers
│   │   │   └── MonitorController.java
│   │   ├── service/             # Business logic layer
│   │   │   ├── SseService.java       # SSE connection management
│   │   │   └── DataSimulatorService.java # Data simulation
│   │   └── model/               # Data models
│   └── pom.xml
│
└── README.md
```

## Quick Start

### Prerequisites

- Node.js 18+
- JDK 21+
- Maven 3.8+

### 1. Start Backend

```bash
cd DataScope_backend

# Compile and run
mvn spring-boot:run

# Or package then run
mvn clean package
java -jar target/DataScope_backend-0.0.1-SNAPSHOT.jar
```

Backend runs at `http://localhost:8080`

### 2. Start Frontend

```bash
cd DataScope_frontend

# Install dependencies
pnpm install

# Development mode
pnpm dev
```

Frontend runs at `http://localhost:5173`

> The frontend Vite configuration includes a proxy that forwards `/api` requests to the backend on port `8080`.

## Data Simulation

The backend `DataSimulatorService` uses `@Scheduled` to generate simulated data every second:

### Initialization Phase (`@PostConstruct`)

| Data                | Description                                         |
| ------------------- | --------------------------------------------------- |
| 36 devices          | All initialized to normal status (status=0)         |
| 5 zones             | Zones A/B/C/D/E, initial output = 0                 |
| Temperature history | Pre-filled with 60 data points (last 60 seconds)    |
| Alarm history       | Pre-generated with 100,000 historical alarm records |

### Runtime (`@Scheduled(fixedRate = 1000)`)

Generates and broadcasts a complete snapshot every second:

1. **Metric Cards** - Total devices (360), online count (355-360), alarm count, today's output
2. **Temperature/Pressure** - Normally distributed random values using `random.nextGaussian()`
3. **Temperature Waveform** - Appends new data points, drops old ones beyond 60 points
4. **Device Status** - 20% chance per second to randomly toggle 1-3 device statuses
5. **Zone Output** - Random increase of 0-4 units per second per zone
6. **Alarms** - 5% chance per second to generate a new alarm (6 types × 3 severity levels)

### Alarm Types

```
Temperature Too High | Pressure Anomaly | Voltage Instability | Speed Anomaly | Vibration Exceeds Limit | Flow Too Low
Units: °C | MPa | V | rpm | mm/s | L/min
```

### Key Design Features

- **ConcurrentLinkedDeque** - Thread-safe and efficient temperature history queue
- **Deep Copy (snapshot)** - Device list deep copied each time to prevent reference exposure to frontend
- **LinkedHashMap** - Maintains insertion order for zone output

## Core Features

### 1. SSE Real-time Push

The backend uses Spring's `SseEmitter` to implement Server-Sent Events, pushing device monitoring data to all connected clients every second:

- Exponential backoff reconnection strategy (1s → 2s → 4s → ... → 30s max)
- Maximum retry limit (10 attempts)
- Automatic counter reset upon successful connection

### 2. Canvas High-Performance Charts

The frontend uses Canvas API for self-rendered charts, offering greater customization and performance compared to third-party chart libraries:

| Chart Type      | Features                                             |
| --------------- | ---------------------------------------------------- |
| **Gauge Chart** | Glow effects, color gradients, lerp smooth animation |
| **Waveform**    | Offscreen Canvas caching, 30fps throttling           |
| **Bar Chart**   | Responsive adaptation, entry animations              |

### 3. Performance Optimizations

- **HiDPI Support** - `devicePixelRatio` support for high-DPI screens
- **Offscreen Caching** - Static elements rendered only once
- **FPS Throttling** - 30fps for waveform, 60fps for gauges
- **Lerp Interpolation** - Smooth transition animations during data changes

## API Endpoints

| Endpoint              | Method | Description               |
| --------------------- | ------ | ------------------------- |
| `/api/monitor/stream` | GET    | SSE real-time data stream |
| `/api/alarms`         | GET    | Alarm list                |
| `/api/monitor/status` | GET    | Monitoring status         |

## License

MIT License
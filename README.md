# Real-Time Order Tracking System

A full-stack real-time order tracking application that simulates a delivery platform (similar to Swiggy/Zomato/Uber Eats). Drivers share live GPS coordinates, which are streamed via **Apache Kafka**, cached in **Redis**, and pushed to customers in real-time over **WebSockets**. Order metadata is persisted in **PostgreSQL**.

---

## Architecture Overview

```
Driver (browser / GPS)
        │
        ▼ POST /tracking/update
  Spring Boot Backend
        │
        ├─► Kafka Producer ──► [location-topic] ──► Kafka Consumer
        │                                                   │
        │                                                   ├─► Redis (driver cache + nearest-driver lookup)
        │                                                   │
        │                                                   └─► WebSocket broadcast ──► Customer (browser)
        │
        ├─► REST /order/** ──► PostgreSQL (order lifecycle)
        │
        └─► WebSocket /ws/location/{orderId}
```

### Data Flow

1. **Driver** sends GPS coordinates every ~2 seconds via `POST /tracking/update`.
2. Backend publishes the `LocationUpdate` to the Kafka topic `location-topic`.
3. **Kafka Consumer** receives the update, applies an idempotency check (skips duplicate coordinates stored in Redis), updates the driver's location in a Redis hash, and broadcasts the JSON payload over the WebSocket channel keyed by `orderId`.
4. **Customer** browser maintains a WebSocket connection to `/ws/location/{orderId}` and receives live updates, rendering the driver's position on a Leaflet map with a real driving route (OSRM) and ETA.
5. When an order is created, the backend queries Redis to find the **nearest available driver** using the Haversine formula, assigns them, and saves the order to PostgreSQL.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.3, Spring WebSocket |
| Messaging | Apache Kafka (JSON serialization, DLT error handler) |
| Cache / State | Redis (driver location hash) |
| Database | PostgreSQL + Spring Data JPA |
| Frontend | Vanilla HTML/CSS/JS, Bootstrap 5, Leaflet.js |
| Routing & ETA | OSRM (Open Source Routing Machine) public API |
| Build | Maven |

---

## Project Structure

```
order-tracking/
├── backend/                        # Spring Boot application
│   ├── pom.xml
│   └── src/main/java/com/tracking/
│       ├── OrderTrackingApplication.java
│       ├── config/
│       │   ├── KafkaConfig.java         # Error handler + DLT retry (3 retries)
│       │   ├── RedisConfig.java         # RedisTemplate bean
│       │   └── TraceFilter.java         # MDC trace ID injected into every request log
│       ├── controller/
│       │   ├── OrderController.java     # POST /order/create, GET /order/{id}, POST /order/{id}/status
│       │   └── TrackingController.java  # POST /tracking/update, POST /tracking/assign
│       ├── entity/
│       │   └── OrderEntity.java         # JPA entity mapped to `orders` table
│       ├── kafka/
│       │   ├── LocationProducer.java    # Publishes LocationUpdate to location-topic
│       │   └── LocationConsumer.java    # Consumes updates, writes Redis, broadcasts WebSocket
│       ├── model/
│       │   ├── LocationUpdate.java      # orderId, driverId, lat, lng, available
│       │   ├── Order.java
│       │   └── OrderStatus.java         # CREATED → ASSIGNED → PICKED → DELIVERED / CANCELLED
│       ├── repository/
│       │   └── OrderRepository.java
│       ├── service/
│       │   ├── OrderService.java        # createAndAssign, get, updateStatus
│       │   └── TrackingService.java     # updateLocation, assignNearestDriver (Haversine)
│       ├── simulator/
│       │   └── DriverSimulator.java     # Scheduled task – simulates 3 drivers (D1/D2/D3) every 3 s
│       └── websocket/
│           ├── LocationWebSocketHandler.java  # ConcurrentHashMap of orderId → sessions
│           └── WebSocketConfig.java           # Registers /ws/location/** endpoint
│
└── frontend/                       # Static HTML/JS frontend (no build tool needed)
    ├── index.html                  # Customer tracking page (main entry point)
    ├── customer.html               # Alternate customer view
    ├── driver.html                 # Driver panel
    ├── css/
    │   └── styles.css
    └── js/
        ├── app.js                  # Leaflet map, OSRM route drawing, ETA calculation
        ├── websocket.js            # WebSocket client + geolocation watcher (index.html)
        ├── customer.js             # Customer-specific tracking logic
        ├── driver.js               # Driver GPS sender (throttled to 1 update / 2 s)
        └── map.js
```

---

## Prerequisites

| Tool | Version |
|---|---|
| Java | 17+ |
| Maven | 3.8+ |
| PostgreSQL | 14+ |
| Apache Kafka | 3.x |
| Redis | 6+ |

Make sure Kafka and Redis are running locally before starting the backend.

---

## Getting Started

### 1. PostgreSQL Setup

```sql
CREATE DATABASE order_tracking;
-- Default credentials used: postgres / postgres (see application.properties)
```

### 2. Start Kafka

```bash
# Start ZooKeeper
bin/zookeeper-server-start.sh config/zookeeper.properties

# Start Kafka broker
bin/kafka-server-start.sh config/server.properties

# Create the topic (optional – auto-created on first publish)
bin/kafka-topics.sh --create --topic location-topic --bootstrap-server localhost:9092 --partitions 1 --replication-factor 1
```

On Windows use `.bat` scripts instead.

### 3. Start Redis

```bash
redis-server
```

### 4. Run the Backend

```bash
cd backend
./mvnw spring-boot:run
```

The server starts on **http://localhost:8080**.

### 5. Open the Frontend

Open any of the HTML files directly in a browser (no build step needed):

| File | Purpose |
|---|---|
| `frontend/index.html` | Customer – enter an Order ID and watch the driver move on the map |
| `frontend/driver.html` | Driver – enter Order ID, click **Start Driving** to stream GPS position |
| `frontend/customer.html` | Alternate customer tracking view |

> **Quick demo (no real driver needed):** The `DriverSimulator` bean runs automatically and simulates three drivers (`D1`, `D2`, `D3`) broadcasting to order `101` every 3 seconds. Open `index.html`, enter `101`, and click **Track Order**.

---

## API Reference

### Order Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/order/create?orderId=&lat=&lng=` | Create order and auto-assign nearest driver |
| `GET` | `/order/{id}` | Get order details |
| `POST` | `/order/{id}/status?status=` | Update order status |

**Order Status values:** `CREATED`, `ASSIGNED`, `PICKED`, `DELIVERED`, `CANCELLED`

### Tracking Endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/tracking/update` | Driver sends a `LocationUpdate` JSON body |
| `POST` | `/tracking/assign?lat=&lng=` | Find and assign nearest available driver |

### WebSocket

| Endpoint | Description |
|---|---|
| `ws://localhost:8080/ws/location/{orderId}` | Subscribe to live location updates for an order |

**LocationUpdate payload (JSON):**
```json
{
  "orderId": "101",
  "driverId": "D1",
  "lat": 12.9716,
  "lng": 77.5946,
  "available": true
}
```

---

## Key Design Decisions

| Concern | Approach |
|---|---|
| **Idempotency** | Consumer compares incoming coordinates to the last known position in Redis; identical updates are dropped |
| **Concurrency** | WebSocket sessions stored in a `ConcurrentHashMap`; each `session.sendMessage` call is `synchronized` on the session object to prevent concurrent write exceptions |
| **Fault tolerance** | Kafka error handler retries failed messages 3 times (1 s backoff) then routes to `location-topic.DLT` |
| **Nearest driver** | Haversine formula over all drivers stored in the Redis hash; selected driver is immediately marked `available = false` |
| **Request tracing** | `TraceFilter` injects a short UUID `traceId` into the MDC for every HTTP request; visible in log output |

---

## Deploying on Render

Render has no native Java runtime, so the backend is containerised with Docker and deployed as a **Docker web service**.

### Infrastructure needed on Render

| Service | Render offering |
|---|---|
| Spring Boot backend | Web Service (Docker) |
| PostgreSQL | Render Managed PostgreSQL |
| Redis | Render Managed Redis |
| Kafka | **External** – Upstash Kafka (free tier) |

> Render does not offer managed Kafka. Use **[Upstash Kafka](https://upstash.com/)** (free serverless tier) or any other cloud Kafka provider.

---

### Step 1 – Create the Dockerfile

A multi-stage `Dockerfile` is already provided at `backend/Dockerfile`:

```dockerfile
# Stage 1: Build the JAR
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

# Stage 2: Run the JAR
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

### Step 2 – Provision managed services on Render

1. **PostgreSQL** → Render Dashboard → **New → PostgreSQL**
   - Note the **Internal Database URL** (used inside Render's private network).

2. **Redis** → Render Dashboard → **New → Redis**
   - Note the **Internal Redis URL**.

---

### Step 3 – Create the Web Service

1. Render Dashboard → **New → Web Service**
2. Connect your GitHub repository.
3. Fill in the settings:

| Field | Value |
|---|---|
| **Language** | `Docker` |
| **Root Directory** | `backend` |
| **Dockerfile Path** | `./Dockerfile` |
| **Branch** | `main` |
| **Region** | Choose the same region as your PostgreSQL and Redis |
| **Instance Type** | Free (or higher) |

4. Click **Advanced** → **Add Environment Variables** and set:

| Key | Value |
|---|---|
| `SPRING_DATASOURCE_URL` | Internal DB URL from Render Postgres (e.g. `jdbc:postgresql://...`) |
| `SPRING_DATASOURCE_USERNAME` | Postgres username |
| `SPRING_DATASOURCE_PASSWORD` | Postgres password |
| `SPRING_REDIS_HOST` | Internal Redis hostname |
| `SPRING_REDIS_PORT` | `6379` |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | Upstash Kafka bootstrap URL |
| `SPRING_KAFKA_PRODUCER_VALUE_SERIALIZER` | `org.springframework.kafka.support.serializer.JsonSerializer` |
| `SPRING_KAFKA_CONSUMER_VALUE_DESERIALIZER` | `org.springframework.kafka.support.serializer.JsonDeserializer` |
| `SPRING_KAFKA_CONSUMER_PROPERTIES_SPRING_JSON_TRUSTED_PACKAGES` | `*` |
| `SPRING_KAFKA_PROPERTIES_SECURITY_PROTOCOL` | `SASL_SSL` *(Upstash requires this)* |
| `SPRING_KAFKA_PROPERTIES_SASL_MECHANISM` | `SCRAM-SHA-256` |
| `SPRING_KAFKA_PROPERTIES_SASL_JAAS_CONFIG` | `org.apache.kafka.common.security.scram.ScramLoginModule required username="<UPSTASH_USER>" password="<UPSTASH_PASS>";` |

> Spring Boot automatically maps `SPRING_DATASOURCE_URL` etc. to `application.properties` keys, so no code changes are needed.

5. Click **Create Web Service**. Render will pull the repo, build the Docker image, and deploy.

---

### Step 4 – Deploy the Frontend

The frontend is pure static HTML/JS. Deploy it for free on **Render Static Site** or **GitHub Pages**:

**Render Static Site:**
1. New → **Static Site** → connect the same repo.
2. Root Directory: `frontend`
3. Build Command: *(leave empty)*
4. Publish Directory: `.`

**After deploying**, update the hardcoded `localhost:8080` URLs in the frontend JS files to your Render backend URL (e.g. `https://order-tracking-backend.onrender.com`):

```
frontend/js/websocket.js  →  ws://localhost:8080  →  wss://<your-backend>.onrender.com
frontend/js/driver.js     →  http://localhost:8080 →  https://<your-backend>.onrender.com
frontend/js/customer.js   →  http://localhost:8080 →  https://<your-backend>.onrender.com
```

> Use `wss://` (secure WebSocket) because Render serves everything over HTTPS.

---

### Step 5 – Verify the deployment

```bash
# Health check
curl https://<your-backend>.onrender.com/order/101

# Send a test location update
curl -X POST https://<your-backend>.onrender.com/tracking/update \
  -H "Content-Type: application/json" \
  -d '{"orderId":"101","driverId":"D1","lat":12.97,"lng":77.59,"available":true}'
```

---

## Running Tests

```bash
cd backend
./mvnw test
```

---

## Dependencies (Backend)

- `spring-boot-starter-web`
- `spring-boot-starter-websocket`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-data-redis`
- `spring-kafka`
- `postgresql`
- `jackson-databind`
- `lombok`

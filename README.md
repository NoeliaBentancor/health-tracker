# Health Tracker — Real-Time Health Metrics Monitoring System

A Spring Boot 3.2 multi-service application that ingests health metrics from the **Health Auto Export** iOS app, publishes them via Kafka, detects anomalies, persists results to PostgreSQL, and streams real-time alerts over WebSocket.

---

## Architecture Overview

```
iOS App (Health Auto Export)
        |
        | HTTP POST /api/v1/metrics
        v
+--------------------+
|  health-ingestor   |  :8081
|  (Spring Boot)     |
|                    |
|  REST Controller   |
|  -> Validation     |
|  -> Kafka Producer |
+--------------------+
        |
        | Kafka topic: health.metrics.raw
        v
+--------------------+
|  health-processor  |  :8082
|  (Spring Boot)     |
|                    |
|  Kafka Consumer    |
|  -> AnomalyDetect  |
|  -> PostgreSQL     |
|  REST Query API    |
|  WebSocket alerts  |
+--------------------+
        |
        +--- PostgreSQL :5432
        +--- WebSocket  /ws/metrics/{userId}
```

## Hexagonal Architecture (per service)

```
com.healthtracker.{service}
  domain/
    model/         <-- Pure Java, no annotations
    port/
      input/       <-- Use case interfaces
      output/      <-- Repository/publisher interfaces
    service/       <-- Business logic (AnomalyDetector, MetricValidationService)
    exception/     <-- Domain exceptions
  application/
    usecase/       <-- @Service implementing input ports
  infrastructure/
    adapter/
      input/
        rest/      <-- @RestController, DTOs, mappers
        kafka/     <-- @KafkaListener consumers
        websocket/ <-- TextWebSocketHandler
      output/
        persistence/ <-- JPA entities, Spring Data repos, mappers
        messaging/   <-- KafkaTemplate publishers
    config/        <-- @Configuration classes
```

### Dependency Direction Rules

```
infrastructure ---> application ---> domain
                                      ^
                               (no reverse deps)
```

- **Domain** has zero framework dependencies (pure Java)
- **Application** depends only on domain ports and services
- **Infrastructure** implements ports and wires everything together
- JPA entities live only in `infrastructure.adapter.output.persistence`
- REST DTOs live only in `infrastructure.adapter.input.rest`
- All mappers are explicit manual classes (no MapStruct)

---

## Prerequisites

- Java 17+
- Docker & Docker Compose
- (Optional) Gradle 8+

---

## Quick Start

### 1. Start infrastructure services

```bash
cd /Users/noeliabentancor/health-metrics/health-tracker
docker-compose up -d
```

Wait for all services to be healthy:

```bash
docker-compose ps
```

### 2. Run health-ingestor (port 8081)

```bash
cd health-ingestor
./gradlew bootRun
```

Or with prod profile:

```bash
KAFKA_BOOTSTRAP_SERVERS=localhost:9092 ./gradlew bootRun --args='--spring.profiles.active=prod'
```

### 3. Run health-processor (port 8082)

```bash
cd health-processor
./gradlew bootRun
```

Or with prod profile:

```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/healthtracker \
DATABASE_USERNAME=health \
DATABASE_PASSWORD=health123 \
KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
./gradlew bootRun --args='--spring.profiles.active=prod'
```

---

## Configuring Health Auto Export (iOS)

1. Open **Health Auto Export** on your iPhone
2. Go to **Settings → Export Destination**
3. Select **REST API**
4. Set URL to: `http://<your-machine-ip>:8081/api/v1/metrics`
5. Set Method: `POST`
6. Set Header: `Content-Type: application/json`
7. Set Body format to **JSON (Batch)**
8. Add your userId in the payload template as `"userId": "your-user-id"`

The app sends payloads in this format:

```json
{
  "userId": "user-123",
  "data": [
    {
      "name": "Heart Rate",
      "units": "bpm",
      "data": [
        { "date": "2024-01-15 10:30:00 +0000", "qty": 75.0, "source": "Apple Watch" }
      ]
    }
  ]
}
```

Supported metric names:
| Health Auto Export Name | Internal MetricType |
|------------------------|---------------------|
| Heart Rate             | HEART_RATE          |
| Steps                  | STEPS               |
| Active Energy          | CALORIES            |
| Oxygen Saturation      | SPO2                |
| HRV                    | HRV                 |

---

## API Reference

### health-ingestor (port 8081)

#### Ingest batch metrics

```bash
curl -X POST http://localhost:8081/api/v1/metrics \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-123",
    "data": [
      {
        "name": "Heart Rate",
        "units": "bpm",
        "data": [
          { "date": "2024-01-15 10:30:00 +0000", "qty": 75.0, "source": "Apple Watch" },
          { "date": "2024-01-15 11:00:00 +0000", "qty": 82.0, "source": "Apple Watch" }
        ]
      },
      {
        "name": "Steps",
        "units": "steps",
        "data": [
          { "date": "2024-01-15 10:00:00 +0000", "qty": 8500.0, "source": "iPhone" }
        ]
      }
    ]
  }'
```

Response (202 Accepted):

```json
{
  "ingestedCount": 3,
  "skippedCount": 0,
  "message": "Successfully ingested 3 metrics, skipped 0"
}
```

#### Health check

```bash
curl http://localhost:8081/actuator/health
```

---

### health-processor (port 8082)

#### Query metrics for a user

```bash
curl "http://localhost:8082/api/v1/metrics?userId=user-123"
```

With time range (ISO-8601 instants):

```bash
curl "http://localhost:8082/api/v1/metrics?userId=user-123&from=2024-01-01T00:00:00Z&to=2024-12-31T23:59:59Z"
```

#### Query alerts for a user

```bash
curl "http://localhost:8082/api/v1/alerts?userId=user-123"
```

Response example:

```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "userId": "user-123",
    "metricId": "660e8400-e29b-41d4-a716-446655440001",
    "severity": "HIGH",
    "message": "Heart rate critically elevated: 195.0 bpm",
    "detectedAt": "2024-01-15T10:30:00Z",
    "acknowledged": false
  }
]
```

#### Get user summary

```bash
curl "http://localhost:8082/api/v1/users/user-123/summary"
```

Response:

```json
{
  "userId": "user-123",
  "totalMetricsCount": 42,
  "unacknowledgedAlertsCount": 2,
  "latestMetricTimestamp": "2024-01-15T11:00:00Z"
}
```

#### Health check

```bash
curl http://localhost:8082/actuator/health
```

---

## WebSocket Connection

Connect to receive real-time alert notifications for a user:

```bash
# Using wscat (npm install -g wscat)
wscat -c ws://localhost:8082/ws/metrics/user-123
```

When an anomaly is detected, you receive a JSON message like:

```json
{
  "alertId": "550e8400-e29b-41d4-a716-446655440000",
  "userId": "user-123",
  "metricId": "660e8400-e29b-41d4-a716-446655440001",
  "severity": "HIGH",
  "message": "Heart rate critically elevated: 195.0 bpm",
  "detectedAt": "2024-01-15T10:30:05Z",
  "acknowledged": false
}
```

JavaScript example:

```javascript
const ws = new WebSocket('ws://localhost:8082/ws/metrics/user-123');
ws.onmessage = (event) => {
  const alert = JSON.parse(event.data);
  console.log(`ALERT [${alert.severity}]: ${alert.message}`);
};
```

---

## Verifying Messages in Kafka UI

1. Open [http://localhost:8080](http://localhost:8080) in your browser
2. Navigate to **Topics → health.metrics.raw**
3. Click **Messages** to see published metrics
4. To check the Dead Letter Topic, navigate to **health.metrics.raw.DLT**

---

## Triggering the Dead Letter Queue (DLQ)

### Method 1: Send malformed JSON

Use a Kafka producer to send a non-JSON payload:

```bash
# Using kafka-console-producer from within the kafka container
docker exec -it kafka kafka-console-producer \
  --broker-list localhost:9092 \
  --topic health.metrics.raw
> {this is not valid json}
```

The consumer will fail to deserialize the message and the ErrorHandlingDeserializer will route it to `health.metrics.raw.DLT`.

### Method 2: Send a metric that fails processing

Send a metric with a `null` userId via a test:

```bash
curl -X POST http://localhost:8081/api/v1/metrics \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "trigger-test",
    "data": [{
      "name": "Heart Rate",
      "units": "bpm",
      "data": [{ "date": "2024-01-15 10:30:00 +0000", "qty": 999999.0, "source": "Test" }]
    }]
  }'
```

Note: The ingestor validates values before publishing. To force a DLQ entry, directly produce a malformed Kafka record. After 3 retries with exponential backoff (1s, 2s, 4s), the message lands in the DLT.

---

## Anomaly Detection Rules

| Metric     | Condition                              | Severity | Message                                          |
|------------|----------------------------------------|----------|--------------------------------------------------|
| HEART_RATE | value > 180 bpm                        | HIGH     | Heart rate critically elevated: {value} bpm      |
| HEART_RATE | value < 40 bpm                         | HIGH     | Heart rate critically low: {value} bpm           |
| SPO2       | value < 92%                            | MEDIUM   | Blood oxygen saturation low: {value}%            |
| HRV        | Drop > 30% vs 7-day moving average     | MEDIUM   | HRV dropped {pct}% below 7-day average           |

---

## Observability

### Prometheus

Access at [http://localhost:9090](http://localhost:9090).

Example queries:
- `http_server_requests_seconds_count{application="health-ingestor"}` — request throughput
- `kafka_consumer_records_consumed_total` — Kafka consumption rate
- `jvm_memory_used_bytes` — heap usage

### Grafana

Access at [http://localhost:3000](http://localhost:3000) (admin/admin).

1. Add Prometheus as a data source: `http://prometheus:9090`
2. Import Spring Boot dashboard (ID: 6756 from Grafana.com)

---

## Running Tests

### Run all tests for health-ingestor

```bash
cd health-ingestor
./gradlew test
```

### Run all tests for health-processor

```bash
cd health-processor
./gradlew test
```

### Run tests with detailed output

```bash
./gradlew test --info
```

### Run a specific test class

```bash
# Ingestor
./gradlew test --tests "com.healthtracker.ingestor.MetricValidationServiceTest"
./gradlew test --tests "com.healthtracker.ingestor.IngestMetricUseCaseImplTest"
./gradlew test --tests "com.healthtracker.ingestor.MetricControllerIntegrationTest"
./gradlew test --tests "com.healthtracker.ingestor.HexagonalArchitectureTest"

# Processor
./gradlew test --tests "com.healthtracker.processor.AnomalyDetectorTest"
./gradlew test --tests "com.healthtracker.processor.ProcessIncomingMetricUseCaseImplTest"
./gradlew test --tests "com.healthtracker.processor.HealthMetricKafkaConsumerIntegrationTest"
./gradlew test --tests "com.healthtracker.processor.HexagonalArchitectureTest"
```

---

## Service Ports Summary

| Service        | Port  | Description                      |
|----------------|-------|----------------------------------|
| health-ingestor| 8081  | REST ingest API                  |
| health-processor| 8082 | REST query API + WebSocket       |
| Kafka          | 9092  | Kafka broker                     |
| Kafka UI       | 8080  | Kafka topic browser              |
| PostgreSQL     | 5432  | Database                         |
| Prometheus     | 9090  | Metrics scraping                 |
| Grafana        | 3000  | Dashboards                       |

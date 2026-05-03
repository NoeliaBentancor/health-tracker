# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

Spring Boot 3.2 / Java 17 multi-service system that ingests health metrics from the **Health Auto Export** iOS app, publishes them to Kafka, detects anomalies, persists to PostgreSQL, and streams real-time alerts over WebSocket.

Two independent Gradle services: `health-ingestor` (port 8081) and `health-processor` (port 8082). Both use Lombok.

## Commands

All commands run from within the service directory (`health-ingestor/` or `health-processor/`).

```bash
# Start infrastructure (Kafka, PostgreSQL, Kafka UI, Prometheus, Grafana)
docker-compose up -d

# Run a service
./gradlew bootRun

# Run with prod profile (processor example)
DATABASE_URL=jdbc:postgresql://localhost:5432/healthtracker \
DATABASE_USERNAME=health DATABASE_PASSWORD=health123 \
KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
./gradlew bootRun --args='--spring.profiles.active=prod'

# Run all tests
./gradlew test

# Run a specific test class
./gradlew test --tests "com.healthtracker.ingestor.MetricValidationServiceTest"
./gradlew test --tests "com.healthtracker.processor.AnomalyDetectorTest"
```

## Architecture

### Data flow

```
iOS App → POST /api/v1/metrics → health-ingestor → Kafka (health.metrics.raw)
       → health-processor → AnomalyDetector → PostgreSQL + WebSocket /ws/metrics/{userId}
```

Failed Kafka deserialization retries 3 times (exponential backoff: 1s/2s/4s) then routes to `health.metrics.raw.DLT`.

### Hexagonal architecture (enforced by ArchUnit tests)

Each service follows strict hexagonal layering:

```
domain/          ← pure Java, zero Spring/framework dependencies
  model/
  port/input/    ← use case interfaces
  port/output/   ← repository/publisher interfaces
  service/       ← business logic (AnomalyDetector, MetricValidationService)
  exception/
application/
  usecase/       ← @Service classes implementing input ports
infrastructure/
  adapter/input/rest/      ← @RestController, DTOs
  adapter/input/kafka/     ← @KafkaListener
  adapter/input/websocket/ ← TextWebSocketHandler
  adapter/output/persistence/ ← JPA entities, Spring Data repos
  adapter/output/messaging/   ← KafkaTemplate publishers
  config/
```

**Dependency rule:** `infrastructure → application → domain` (never reversed). JPA entities stay in `persistence`, REST DTOs stay in `rest`. All mappers are manual (no MapStruct).

The `HexagonalArchitectureTest` in each service enforces these rules at test time.

### Key domain logic

**AnomalyDetector** (processor) is a plain Java class — no annotations. Rules:
- `HEART_RATE > 180` or `< 40` → HIGH severity
- `SPO2 < 92%` → MEDIUM severity
- `HRV` drop > 30% vs 7-day moving average → MEDIUM severity

### Database

Schema managed by Flyway. Two tables: `health_metrics` and `anomaly_alerts`. Migration files live in `health-processor/src/main/resources/db/migration/`. The processor uses `ddl-auto: validate` — schema changes always need a new migration file.

### Kafka topic

`health.metrics.raw` — JSON-serialized `HealthMetricMessage`. Consumer group: `health-processor-group`.

### Metric name mapping

Health Auto Export iOS names map to internal `MetricType` enum: `Heart Rate → HEART_RATE`, `Steps → STEPS`, `Active Energy → CALORIES`, `Oxygen Saturation → SPO2`, `HRV → HRV`.

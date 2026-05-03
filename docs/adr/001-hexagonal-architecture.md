# ADR-001: Hexagonal Architecture (Ports & Adapters)

**Status:** Accepted  
**Date:** 2026-05-03

## Context

The system ingests health data from an iOS app, publishes it over Kafka, and detects anomalies. The business logic (anomaly rules, validation) must be independently testable without a running Kafka broker or PostgreSQL database.

## Decision

Enforce strict hexagonal layering in each service:

```
domain/          ← pure Java, zero Spring/framework dependencies
application/     ← @Service orchestrators implementing input ports
infrastructure/  ← Spring, JPA, Kafka, WebSocket adapters
```

Dependency direction is `infrastructure → application → domain`. ArchUnit tests enforce this at build time.

## Consequences

- Domain classes are pure Java records/classes — tested without Spring context.
- `AnomalyDetector` and `MetricValidationService` receive collaborators (Clock, IdGenerator, thresholds) via constructor injection from `@Configuration` classes in infrastructure.
- JPA entities stay in `persistence/`; REST DTOs stay in `rest/`. No leakage of persistence concerns into domain.

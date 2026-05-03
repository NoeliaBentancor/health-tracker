# ADR-003: Idempotent Metric Ingestion

**Status:** Accepted  
**Date:** 2026-05-03

## Context

Kafka's at-least-once delivery guarantee means the processor may receive the same message more than once — on consumer restart, rebalance, or retry.

## Decision

1. The ingestor stamps each `IngestMetricCommand` with a `externalId` (UUID) before publishing.
2. The `externalId` becomes the Kafka message key AND the `id` field in `HealthMetricMessage`.
3. The processor uses the `externalId` as the primary key in `health_metrics` (which has a `UNIQUE` constraint on `id`).
4. `MetricRepositoryAdapter.saveIfAbsent()` checks `existsById` before inserting and catches `DataIntegrityViolationException` for the concurrent-insertion race condition.
5. If the save returns `false` (duplicate), the use case logs and returns without re-detecting anomalies.

## Consequences

- Same message delivered twice → second delivery is a no-op.
- The `externalId` is visible in logs for end-to-end correlation.
- Trade-off: one extra `SELECT` per insert. Acceptable at current scale; a future native `INSERT ... ON CONFLICT DO NOTHING` query can replace this.

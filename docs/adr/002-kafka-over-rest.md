# ADR-002: Kafka for Ingestor-to-Processor Communication

**Status:** Accepted  
**Date:** 2026-05-03

## Context

The ingestor receives high-frequency batches from the iOS app. The processor needs to persist, analyse, and alert — operations that are slower than ingestion.

## Decision

Use a Kafka topic (`health.metrics.raw`) between the two services instead of synchronous HTTP.

## Consequences

- Decouples ingestion throughput from processing latency.
- Enables backpressure: Kafka consumer can lag without the ingestor slowing down.
- Requires idempotent ingestion (handled via `externalId` deduplication in V3 migration).
- Kafka producer is configured with `enable.idempotence=true` and `acks=all` for at-least-once delivery with ordering guarantees per partition.
- Failed processing retries 3 times (exponential backoff) then routes to `health.metrics.raw.DLT` for manual inspection via `GET /api/v1/admin/dlq`.

package com.healthtracker.ingestor.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Command record carrying all data needed to ingest a single health metric.
 *
 * <p>{@code externalId} is a stable idempotency key set by the ingestor and forwarded as the Kafka
 * message's {@code externalId}. The processor uses it to deduplicate redeliveries.
 */
public record IngestMetricCommand(
    UUID externalId,
    String userId,
    MetricType metricType,
    double value,
    String unit,
    Instant recordedAt,
    String sourceDevice) {}

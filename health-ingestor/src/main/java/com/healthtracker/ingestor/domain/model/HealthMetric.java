package com.healthtracker.ingestor.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable value object representing a single health metric data point.
 * Pure domain object — no framework or persistence annotations.
 *
 * <p>{@code externalId} is the stable idempotency key forwarded to the Kafka message.
 */
public record HealthMetric(
    UUID externalId,
    MetricType metricType,
    double value,
    String unit,
    Instant recordedAt,
    String sourceDevice,
    String userId) {}

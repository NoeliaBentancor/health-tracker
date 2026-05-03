package com.healthtracker.contracts;

import java.time.Instant;
import java.util.UUID;

/**
 * Kafka message payload published by health-ingestor and consumed by health-processor.
 *
 * <p>{@code externalId} is a stable client-assigned UUID used for idempotent processing. The
 * ingestor stamps it once per metric; the processor uses it to skip duplicate deliveries.
 */
public record HealthMetricMessage(
    UUID externalId,
    String userId,
    MetricType metricType,
    double value,
    String unit,
    Instant recordedAt,
    String sourceDevice) {}

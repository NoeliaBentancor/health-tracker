package com.healthtracker.processor.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain entity representing a persisted health metric.
 * Pure domain object — no JPA or Jackson annotations.
 */
@Getter
@Builder
public class HealthMetric {
    private UUID id;
    private String userId;
    private MetricType metricType;
    private double value;
    private String unit;
    private Instant recordedAt;
    private Instant receivedAt;
    private String sourceDevice;
}

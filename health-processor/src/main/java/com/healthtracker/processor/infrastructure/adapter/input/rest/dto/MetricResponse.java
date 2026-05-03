package com.healthtracker.processor.infrastructure.adapter.input.rest.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * REST response DTO for a single health metric. Never exposes domain entities directly.
 */
public record MetricResponse(
        UUID id,
        String userId,
        String metricType,
        double value,
        String unit,
        Instant recordedAt,
        Instant receivedAt,
        String sourceDevice
) {}

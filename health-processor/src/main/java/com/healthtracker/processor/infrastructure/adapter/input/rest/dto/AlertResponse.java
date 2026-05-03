package com.healthtracker.processor.infrastructure.adapter.input.rest.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * REST response DTO for a single anomaly alert. Never exposes domain entities directly.
 */
public record AlertResponse(
        UUID id,
        String userId,
        UUID metricId,
        String severity,
        String message,
        Instant detectedAt,
        boolean acknowledged
) {}

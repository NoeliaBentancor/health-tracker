package com.healthtracker.processor.infrastructure.adapter.input.rest.dto;

import java.time.Instant;

/**
 * REST response DTO for a user's health activity summary.
 */
public record UserSummaryResponse(
        String userId,
        long totalMetricsCount,
        long unacknowledgedAlertsCount,
        Instant latestMetricTimestamp
) {}

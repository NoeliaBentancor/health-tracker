package com.healthtracker.processor.domain.model;

import java.time.Instant;

/**
 * Domain value object summarizing a user's health metrics activity.
 */
public record UserSummary(
        String userId,
        long totalMetricsCount,
        long unacknowledgedAlertsCount,
        Instant latestMetricTimestamp
) {}

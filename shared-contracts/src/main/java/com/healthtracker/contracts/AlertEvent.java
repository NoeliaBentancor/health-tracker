package com.healthtracker.contracts;

import java.time.Instant;
import java.util.UUID;

/**
 * WebSocket push payload sent to the client when an anomaly alert is detected.
 * Owned by shared-contracts so the outbound WebSocket serialization is typed.
 */
public record AlertEvent(
    UUID alertId,
    String userId,
    UUID metricId,
    String severity,
    String message,
    Instant detectedAt,
    boolean acknowledged) {}

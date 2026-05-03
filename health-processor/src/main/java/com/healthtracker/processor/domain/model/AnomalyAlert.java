package com.healthtracker.processor.domain.model;

import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

/**
 * Domain entity representing a detected health anomaly alert.
 * Pure domain object — no JPA or Jackson annotations.
 */
@Getter
@Builder
public class AnomalyAlert {
  private UUID id;
  private String userId;
  private UUID metricId;
  private Severity severity;
  private String message;
  private Instant detectedAt;
  private boolean acknowledged;

  /**
   * Returns a new alert with {@code acknowledged = true} and the given timestamp.
   * Domain-level behavior — the caller decides when acknowledgement happens.
   */
  public AnomalyAlert acknowledge(Instant acknowledgedAt) {
    return AnomalyAlert.builder()
        .id(this.id)
        .userId(this.userId)
        .metricId(this.metricId)
        .severity(this.severity)
        .message(this.message)
        .detectedAt(this.detectedAt)
        .acknowledged(true)
        .build();
  }
}

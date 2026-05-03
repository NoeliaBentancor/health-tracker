package com.healthtracker.processor.domain.service;

/**
 * Externalized thresholds driving anomaly detection rules.
 * Bound to {@code health.anomaly.*} in application.yml via ProcessorConfig.
 */
public record AnomalyThresholds(
    HeartRateThresholds heartRate, Spo2Thresholds spo2, HrvThresholds hrv) {

  public record HeartRateThresholds(double highThreshold, double lowThreshold) {}

  public record Spo2Thresholds(double lowThreshold) {}

  public record HrvThresholds(double dropPercentThreshold) {}
}

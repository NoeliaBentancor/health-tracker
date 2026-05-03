package com.healthtracker.processor.domain.service;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Strategy interface for a single anomaly detection rule.
 * Adding a new rule is a new class — no modification of existing code.
 */
public interface AnomalyRule {

  /**
   * Evaluates this rule against the metric.
   *
   * @param metric the metric to inspect
   * @param sevenDayHrvAverage populated only when metricType is HRV
   * @return an alert if this rule triggered, empty otherwise
   */
  Optional<AnomalyAlert> evaluate(HealthMetric metric, OptionalDouble sevenDayHrvAverage);
}

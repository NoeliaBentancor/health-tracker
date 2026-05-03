package com.healthtracker.processor.domain.service;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Domain service that detects anomalies in health metrics.
 *
 * <p>Pure Java — no framework annotations. Each detection rule is a separate {@link AnomalyRule}
 * implementation; adding a new rule requires no changes to this class.
 */
public class AnomalyDetector {

  private final List<AnomalyRule> rules;

  public AnomalyDetector(List<AnomalyRule> rules) {
    this.rules = List.copyOf(rules);
  }

  /**
   * Evaluates all rules against the metric and returns any triggered alerts.
   *
   * @param metric the health metric to analyse
   * @param sevenDayHrvAverage the 7-day HRV average (only relevant for HRV metrics)
   * @return list of detected anomaly alerts (may be empty)
   */
  public List<AnomalyAlert> detect(HealthMetric metric, OptionalDouble sevenDayHrvAverage) {
    return rules.stream()
        .flatMap(rule -> rule.evaluate(metric, sevenDayHrvAverage).stream())
        .toList();
  }
}

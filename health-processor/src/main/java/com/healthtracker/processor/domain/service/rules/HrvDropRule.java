package com.healthtracker.processor.domain.service.rules;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import com.healthtracker.processor.domain.model.Severity;
import com.healthtracker.processor.domain.port.output.IdGenerator;
import com.healthtracker.processor.domain.service.AnomalyRule;
import com.healthtracker.processor.domain.service.AnomalyThresholds;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalDouble;

public class HrvDropRule implements AnomalyRule {

  private final double dropPercentThreshold;
  private final Clock clock;
  private final IdGenerator ids;

  public HrvDropRule(AnomalyThresholds thresholds, Clock clock, IdGenerator ids) {
    this.dropPercentThreshold = thresholds.hrv().dropPercentThreshold();
    this.clock = clock;
    this.ids = ids;
  }

  @Override
  public Optional<AnomalyAlert> evaluate(HealthMetric metric, OptionalDouble sevenDayHrvAverage) {
    if (metric.getMetricType() != MetricType.HRV || sevenDayHrvAverage.isEmpty()) {
      return Optional.empty();
    }
    double avg = sevenDayHrvAverage.getAsDouble();
    if (avg <= 0) {
      return Optional.empty();
    }
    double dropPercent = ((avg - metric.getValue()) / avg) * 100.0;
    if (dropPercent <= dropPercentThreshold) {
      return Optional.empty();
    }
    return Optional.of(
        AnomalyAlert.builder()
            .id(ids.generate())
            .userId(metric.getUserId())
            .metricId(metric.getId())
            .severity(Severity.MEDIUM)
            .message(
                String.format("HRV dropped %.1f%% below 7-day average", dropPercent))
            .detectedAt(Instant.now(clock))
            .acknowledged(false)
            .build());
  }
}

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

public class HighHeartRateRule implements AnomalyRule {

  private final double threshold;
  private final Clock clock;
  private final IdGenerator ids;

  public HighHeartRateRule(AnomalyThresholds thresholds, Clock clock, IdGenerator ids) {
    this.threshold = thresholds.heartRate().highThreshold();
    this.clock = clock;
    this.ids = ids;
  }

  @Override
  public Optional<AnomalyAlert> evaluate(HealthMetric metric, OptionalDouble sevenDayHrvAverage) {
    if (metric.getMetricType() != MetricType.HEART_RATE || metric.getValue() <= threshold) {
      return Optional.empty();
    }
    return Optional.of(
        AnomalyAlert.builder()
            .id(ids.generate())
            .userId(metric.getUserId())
            .metricId(metric.getId())
            .severity(Severity.HIGH)
            .message(
                String.format("Heart rate critically elevated: %.1f bpm", metric.getValue()))
            .detectedAt(Instant.now(clock))
            .acknowledged(false)
            .build());
  }
}

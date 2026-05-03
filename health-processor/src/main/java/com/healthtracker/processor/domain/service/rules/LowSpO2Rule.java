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

public class LowSpO2Rule implements AnomalyRule {

  private final double threshold;
  private final Clock clock;
  private final IdGenerator ids;

  public LowSpO2Rule(AnomalyThresholds thresholds, Clock clock, IdGenerator ids) {
    this.threshold = thresholds.spo2().lowThreshold();
    this.clock = clock;
    this.ids = ids;
  }

  @Override
  public Optional<AnomalyAlert> evaluate(HealthMetric metric, OptionalDouble sevenDayHrvAverage) {
    if (metric.getMetricType() != MetricType.SPO2 || metric.getValue() >= threshold) {
      return Optional.empty();
    }
    return Optional.of(
        AnomalyAlert.builder()
            .id(ids.generate())
            .userId(metric.getUserId())
            .metricId(metric.getId())
            .severity(Severity.MEDIUM)
            .message(
                String.format(
                    "Blood oxygen saturation low: %.1f%%", metric.getValue()))
            .detectedAt(Instant.now(clock))
            .acknowledged(false)
            .build());
  }
}

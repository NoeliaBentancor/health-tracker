package com.healthtracker.ingestor.domain.service;

import com.healthtracker.ingestor.domain.exception.InvalidMetricException;
import com.healthtracker.ingestor.domain.model.IngestMetricCommand;
import com.healthtracker.ingestor.domain.model.MetricType;
import java.util.Map;

/**
 * Domain service that enforces business validation rules for each metric type.
 * Pure Java — no framework dependencies.
 *
 * <p>Rules are declared in {@link #RANGES}, a metric-type-keyed map. Adding a new metric type
 * means adding an entry here — no existing code is modified.
 */
public class MetricValidationService {

  private record ValueRange(double min, double max, boolean minInclusive, boolean maxInclusive) {
    boolean contains(double value) {
      boolean lo = minInclusive ? value >= min : value > min;
      boolean hi = maxInclusive ? value <= max : value < max;
      return lo && hi;
    }

    String describe() {
      String lo = minInclusive ? ">= " + min : "> " + min;
      String hi = maxInclusive ? "<= " + max : "< " + max;
      return lo + " and " + hi;
    }
  }

  private static final Map<MetricType, ValueRange> RANGES =
      Map.of(
          MetricType.HEART_RATE, new ValueRange(0, 300, false, false),
          MetricType.STEPS, new ValueRange(0, Double.MAX_VALUE, true, true),
          MetricType.CALORIES, new ValueRange(0, Double.MAX_VALUE, true, true),
          MetricType.SPO2, new ValueRange(0, 100, true, true),
          MetricType.HRV, new ValueRange(0, Double.MAX_VALUE, true, true),
          MetricType.WALKING_STEP_LENGTH, new ValueRange(0, Double.MAX_VALUE, false, true));

  public void validate(IngestMetricCommand command) {
    if (command.userId() == null || command.userId().isBlank()) {
      throw new InvalidMetricException("userId must not be blank");
    }
    if (command.metricType() == null) {
      throw new InvalidMetricException("metricType must not be null");
    }

    ValueRange range = RANGES.get(command.metricType());
    if (range == null) {
      throw new InvalidMetricException("Unsupported metric type: " + command.metricType());
    }
    if (!range.contains(command.value())) {
      throw new InvalidMetricException(
          command.metricType() + " value must be "
              + range.describe()
              + ", but was: " + command.value());
    }
  }
}

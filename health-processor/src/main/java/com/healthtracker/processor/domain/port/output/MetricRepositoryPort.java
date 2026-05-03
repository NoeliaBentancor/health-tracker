package com.healthtracker.processor.domain.port.output;

import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

/** Output port for persisting and querying health metrics. */
public interface MetricRepositoryPort {

  /**
   * Persists the metric only if no row with the same {@code id} (the {@code externalId} stamped by
   * the ingestor) already exists.
   *
   * @return {@code true} if the row was inserted, {@code false} if it was a duplicate
   */
  boolean saveIfAbsent(HealthMetric metric);

  List<HealthMetric> findByUserId(String userId, Instant from, Instant to);

  Optional<HealthMetric> findById(UUID id);

  OptionalDouble findAverageValueByUserIdAndMetricType(
      String userId, MetricType metricType, Instant from, Instant to);
}

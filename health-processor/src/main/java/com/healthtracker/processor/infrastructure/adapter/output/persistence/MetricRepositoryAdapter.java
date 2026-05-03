package com.healthtracker.processor.infrastructure.adapter.output.persistence;

import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import com.healthtracker.processor.domain.port.output.MetricRepositoryPort;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MetricRepositoryAdapter implements MetricRepositoryPort {

  private static final Logger log = LoggerFactory.getLogger(MetricRepositoryAdapter.class);

  private final HealthMetricJpaRepository jpaRepository;
  private final HealthMetricJpaMapper mapper;

  @Override
  public boolean saveIfAbsent(HealthMetric metric) {
    if (jpaRepository.existsById(metric.getId())) {
      log.debug("Metric already exists, skipping insert: id={}", metric.getId());
      return false;
    }
    try {
      jpaRepository.save(mapper.toJpa(metric));
      return true;
    } catch (DataIntegrityViolationException e) {
      // Race condition: another thread inserted between existsById and save — treat as duplicate
      log.debug("Concurrent duplicate metric detected, skipping: id={}", metric.getId());
      return false;
    }
  }

  @Override
  public List<HealthMetric> findByUserId(String userId, Instant from, Instant to) {
    return jpaRepository.findByUserIdAndRecordedAtBetween(userId, from, to).stream()
        .map(mapper::toDomain)
        .collect(Collectors.toList());
  }

  @Override
  public Optional<HealthMetric> findById(UUID id) {
    return jpaRepository.findById(id).map(mapper::toDomain);
  }

  @Override
  public OptionalDouble findAverageValueByUserIdAndMetricType(
      String userId, MetricType metricType, Instant from, Instant to) {
    Double avg =
        jpaRepository.findAverageValueByUserIdAndMetricTypeAndRecordedAtBetween(
            userId, metricType.name(), from, to);
    return avg != null ? OptionalDouble.of(avg) : OptionalDouble.empty();
  }
}

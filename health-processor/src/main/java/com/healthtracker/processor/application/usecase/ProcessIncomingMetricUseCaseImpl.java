package com.healthtracker.processor.application.usecase;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import com.healthtracker.processor.domain.port.input.ProcessIncomingMetricUseCase;
import com.healthtracker.processor.domain.port.output.AlertNotifierPort;
import com.healthtracker.processor.domain.port.output.AlertRepositoryPort;
import com.healthtracker.processor.domain.port.output.MetricRepositoryPort;
import com.healthtracker.processor.domain.service.AnomalyDetector;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.OptionalDouble;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProcessIncomingMetricUseCaseImpl implements ProcessIncomingMetricUseCase {

  private static final Logger log = LoggerFactory.getLogger(ProcessIncomingMetricUseCaseImpl.class);

  private final MetricRepositoryPort metricRepositoryPort;
  private final AlertRepositoryPort alertRepositoryPort;
  private final AlertNotifierPort alertNotifierPort;
  private final AnomalyDetector anomalyDetector;
  private final MeterRegistry meterRegistry;
  private final Clock clock;

  @Override
  @Transactional
  public void process(HealthMetric metric) {
    log.debug(
        "Processing metric: userId={}, metricType={}, id={}",
        metric.getUserId(),
        metric.getMetricType(),
        metric.getId());

    boolean saved = metricRepositoryPort.saveIfAbsent(metric);
    if (!saved) {
      log.info(
          "Duplicate metric skipped (idempotent): id={}, userId={}",
          metric.getId(),
          metric.getUserId());
      counter("health_metrics_processed_total", metric.getMetricType().name(), "duplicate")
          .increment();
      return;
    }

    counter("health_metrics_processed_total", metric.getMetricType().name(), "new").increment();
    log.debug("Metric persisted: id={}, userId={}", metric.getId(), metric.getUserId());

    OptionalDouble sevenDayHrvAverage = OptionalDouble.empty();
    if (metric.getMetricType() == MetricType.HRV) {
      Instant to = Instant.now(clock);
      Instant from = to.minus(7, ChronoUnit.DAYS);
      sevenDayHrvAverage =
          metricRepositoryPort.findAverageValueByUserIdAndMetricType(
              metric.getUserId(), MetricType.HRV, from, to);
    }

    List<AnomalyAlert> alerts = anomalyDetector.detect(metric, sevenDayHrvAverage);
    log.debug(
        "Anomaly detection: userId={}, metricType={}, alerts={}",
        metric.getUserId(),
        metric.getMetricType(),
        alerts.size());

    for (AnomalyAlert alert : alerts) {
      AnomalyAlert savedAlert = alertRepositoryPort.save(alert);
      counter("health_anomalies_detected_total", alert.getSeverity().name(), savedAlert.getUserId())
          .increment();
      log.warn(
          "Anomaly alert saved: id={}, userId={}, severity={}, message={}",
          savedAlert.getId(),
          savedAlert.getUserId(),
          savedAlert.getSeverity(),
          savedAlert.getMessage());
      alertNotifierPort.notify(savedAlert);
    }
  }

  private Counter counter(String name, String... tags) {
    io.micrometer.core.instrument.Counter.Builder builder = Counter.builder(name);
    for (int i = 0; i + 1 < tags.length; i += 2) {
      builder.tag(tags[i], tags[i + 1]);
    }
    return builder.register(meterRegistry);
  }
}

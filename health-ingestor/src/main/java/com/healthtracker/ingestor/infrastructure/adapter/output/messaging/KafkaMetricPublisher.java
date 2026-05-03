package com.healthtracker.ingestor.infrastructure.adapter.output.messaging;

import com.healthtracker.contracts.HealthMetricMessage;
import com.healthtracker.contracts.MetricType;
import com.healthtracker.contracts.Topics;
import com.healthtracker.ingestor.domain.model.HealthMetric;
import com.healthtracker.ingestor.domain.port.output.MetricPublisherPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Component
@RequiredArgsConstructor
public class  KafkaMetricPublisher implements MetricPublisherPort {

  private static final Logger log = LoggerFactory.getLogger(KafkaMetricPublisher.class);

  private final KafkaTemplate<String, HealthMetricMessage> kafkaTemplate;
  private final MeterRegistry meterRegistry;

  @Override
  @CircuitBreaker(name = "kafkaPublisher")
  @Retry(name = "kafkaPublisher")
  public void publish(HealthMetric metric) {
    HealthMetricMessage message =
        new HealthMetricMessage(
            metric.externalId(),
            metric.userId(),
            MetricType.valueOf(metric.metricType().name()),
            metric.value(),
            metric.unit(),
            metric.recordedAt(),
            metric.sourceDevice());

    log.debug(
        "Publishing metric: topic={}, key={}, metricType={}, externalId={}",
        Topics.HEALTH_METRICS_RAW,
        metric.userId(),
        metric.metricType(),
        metric.externalId());

    CompletableFuture<SendResult<String, HealthMetricMessage>> future =
        kafkaTemplate.send(Topics.HEALTH_METRICS_RAW, metric.userId(), message);

    future.whenComplete(
        (result, ex) -> {
          if (ex != null) {
            log.error(
                "Failed to publish metric: userId={}, metricType={}, externalId={}, error={}",
                metric.userId(),
                metric.metricType(),
                metric.externalId(),
                ex.getMessage(),
                ex);
            counter("publish", metric.metricType().name(), "failure").increment();
          } else {
            log.debug(
                "Metric published: topic={}, partition={}, offset={}, externalId={}",
                result.getRecordMetadata().topic(),
                result.getRecordMetadata().partition(),
                result.getRecordMetadata().offset(),
                metric.externalId());
            counter("publish", metric.metricType().name(), "success").increment();
          }
        });
  }

  private Counter counter(String operation, String metricType, String outcome) {
    return Counter.builder("health_metrics_ingested_total")
        .tag("operation", operation)
        .tag("type", metricType)
        .tag("outcome", outcome)
        .register(meterRegistry);
  }
}

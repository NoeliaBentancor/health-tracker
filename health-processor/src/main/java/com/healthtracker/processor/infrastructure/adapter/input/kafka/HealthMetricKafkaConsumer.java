package com.healthtracker.processor.infrastructure.adapter.input.kafka;

import com.healthtracker.contracts.HealthMetricMessage;
import com.healthtracker.contracts.Topics;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import com.healthtracker.processor.domain.port.input.ProcessIncomingMetricUseCase;
import jakarta.validation.ValidationException;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HealthMetricKafkaConsumer {

  private static final Logger log = LoggerFactory.getLogger(HealthMetricKafkaConsumer.class);

  private final ProcessIncomingMetricUseCase processIncomingMetricUseCase;

  @RetryableTopic(
      attempts = "4",
      backoff = @Backoff(delay = 1000, multiplier = 2.0, maxDelay = 4000),
      exclude = {ValidationException.class, IllegalArgumentException.class},
      topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_DELAY_VALUE)
  @KafkaListener(topics = Topics.HEALTH_METRICS_RAW, groupId = "health-processor-group")
  public void consume(
      @Payload HealthMetricMessage message,
      @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
      @Header(KafkaHeaders.OFFSET) long offset,
      @Header(value = "X-Correlation-Id", required = false) String correlationId) {

    if (correlationId != null) {
      MDC.put("traceId", correlationId);
    }
    try {
      log.info(
          "Received metric: userId={}, metricType={}, externalId={}, partition={}, offset={}",
          message.userId(),
          message.metricType(),
          message.externalId(),
          partition,
          offset);

      processIncomingMetricUseCase.process(mapToDomain(message));
    } finally {
      MDC.remove("traceId");
    }
  }

  @DltHandler
  public void handleDlt(
      @Payload HealthMetricMessage message,
      @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
      @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
      @Header(KafkaHeaders.OFFSET) long offset) {

    log.error(
        "Message reached DLT: topic={}, partition={}, offset={}, userId={}, metricType={}, "
            + "externalId={}. Inspect via GET /api/v1/admin/dlq",
        topic,
        partition,
        offset,
        message.userId(),
        message.metricType(),
        message.externalId());
  }

  private HealthMetric mapToDomain(HealthMetricMessage message) {
    return HealthMetric.builder()
        .id(message.externalId())
        .userId(message.userId())
        .metricType(MetricType.valueOf(message.metricType().name()))
        .value(message.value())
        .unit(message.unit())
        .recordedAt(message.recordedAt())
        .receivedAt(Instant.now())
        .sourceDevice(message.sourceDevice())
        .build();
  }
}

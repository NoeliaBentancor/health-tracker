package com.healthtracker.ingestor.application.usecase;

import com.healthtracker.ingestor.domain.model.HealthMetric;
import com.healthtracker.ingestor.domain.model.IngestMetricCommand;
import com.healthtracker.ingestor.domain.port.input.IngestMetricUseCase;
import com.healthtracker.ingestor.domain.port.output.MetricPublisherPort;
import com.healthtracker.ingestor.domain.service.MetricValidationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IngestMetricUseCaseImpl implements IngestMetricUseCase {

  private static final Logger log = LoggerFactory.getLogger(IngestMetricUseCaseImpl.class);

  private final MetricValidationService metricValidationService;
  private final MetricPublisherPort metricPublisherPort;

  @Override
  public void validateOnly(IngestMetricCommand command) {
    metricValidationService.validate(command);
  }

  @Override
  public void ingest(IngestMetricCommand command) {
    log.debug(
        "Ingesting: userId={}, metricType={}, externalId={}",
        command.userId(),
        command.metricType(),
        command.externalId());

    metricValidationService.validate(command);

    HealthMetric metric =
        new HealthMetric(
            command.externalId(),
            command.metricType(),
            command.value(),
            command.unit(),
            command.recordedAt(),
            command.sourceDevice(),
            command.userId());

    metricPublisherPort.publish(metric);
    log.info(
        "Metric published: userId={}, metricType={}, externalId={}",
        metric.userId(),
        metric.metricType(),
        metric.externalId());
  }
}

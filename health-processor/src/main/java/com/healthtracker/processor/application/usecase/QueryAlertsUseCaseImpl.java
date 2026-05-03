package com.healthtracker.processor.application.usecase;

import com.healthtracker.processor.domain.exception.ResourceNotFoundException;
import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.UserSummary;
import com.healthtracker.processor.domain.port.input.QueryAlertsUseCase;
import com.healthtracker.processor.domain.port.output.AlertRepositoryPort;
import com.healthtracker.processor.domain.port.output.MetricRepositoryPort;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class QueryAlertsUseCaseImpl implements QueryAlertsUseCase {

  private static final Logger log = LoggerFactory.getLogger(QueryAlertsUseCaseImpl.class);

  private final AlertRepositoryPort alertRepositoryPort;
  private final MetricRepositoryPort metricRepositoryPort;
  private final Clock clock;

  @Override
  @Transactional(readOnly = true)
  public List<AnomalyAlert> findAlertsByUserId(String userId) {
    return alertRepositoryPort.findByUserId(userId);
  }

  @Override
  @Transactional(readOnly = true)
  public UserSummary getSummary(String userId) {
    List<HealthMetric> allMetrics =
        metricRepositoryPort.findByUserId(userId, Instant.EPOCH, Instant.now(clock));
    Optional<Instant> latestTimestamp =
        allMetrics.stream().map(HealthMetric::getRecordedAt).max(Comparator.naturalOrder());
    long unacknowledged = alertRepositoryPort.countUnacknowledgedByUserId(userId);
    return new UserSummary(userId, allMetrics.size(), unacknowledged, latestTimestamp.orElse(null));
  }

  @Override
  @Transactional
  public AnomalyAlert acknowledgeAlert(UUID alertId) {
    AnomalyAlert alert =
        alertRepositoryPort
            .findById(alertId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Alert not found: " + alertId));
    if (alert.isAcknowledged()) {
      return alert;
    }
    AnomalyAlert acknowledged = alert.acknowledge(Instant.now(clock));
    return alertRepositoryPort.save(acknowledged);
  }
}

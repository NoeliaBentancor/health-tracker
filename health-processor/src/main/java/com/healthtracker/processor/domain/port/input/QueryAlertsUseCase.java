package com.healthtracker.processor.domain.port.input;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.UserSummary;
import java.util.List;
import java.util.UUID;

/** Input port for querying and managing anomaly alerts. */
public interface QueryAlertsUseCase {

  List<AnomalyAlert> findAlertsByUserId(String userId);

  UserSummary getSummary(String userId);

  /** Acknowledges the alert, marking it as reviewed. */
  AnomalyAlert acknowledgeAlert(UUID alertId);
}

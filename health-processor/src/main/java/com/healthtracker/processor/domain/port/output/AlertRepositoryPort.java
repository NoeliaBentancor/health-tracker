package com.healthtracker.processor.domain.port.output;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Output port for persisting and querying anomaly alerts. */
public interface AlertRepositoryPort {

  AnomalyAlert save(AnomalyAlert alert);

  Optional<AnomalyAlert> findById(UUID id);

  List<AnomalyAlert> findByUserId(String userId);

  long countUnacknowledgedByUserId(String userId);
}

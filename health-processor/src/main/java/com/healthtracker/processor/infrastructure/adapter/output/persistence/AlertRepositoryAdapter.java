package com.healthtracker.processor.infrastructure.adapter.output.persistence;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.port.output.AlertRepositoryPort;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AlertRepositoryAdapter implements AlertRepositoryPort {

  private static final Logger log = LoggerFactory.getLogger(AlertRepositoryAdapter.class);

  private final AnomalyAlertJpaRepository jpaRepository;
  private final AlertJpaMapper mapper;

  @Override
  public AnomalyAlert save(AnomalyAlert alert) {
    AnomalyAlertJpaEntity saved = jpaRepository.save(mapper.toJpa(alert));
    log.debug("Persisted alert: id={}", saved.getId());
    return mapper.toDomain(saved);
  }

  @Override
  public Optional<AnomalyAlert> findById(UUID id) {
    return jpaRepository.findById(id).map(mapper::toDomain);
  }

  @Override
  public List<AnomalyAlert> findByUserId(String userId) {
    return jpaRepository.findByUserIdOrderByDetectedAtDesc(userId).stream()
        .map(mapper::toDomain)
        .collect(Collectors.toList());
  }

  @Override
  public long countUnacknowledgedByUserId(String userId) {
    return jpaRepository.countUnacknowledgedByUserId(userId);
  }
}

package com.healthtracker.processor.infrastructure.adapter.output.persistence;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.Severity;
import org.springframework.stereotype.Component;

/**
 * Manual mapper between the domain {@link AnomalyAlert} entity
 * and the JPA {@link AnomalyAlertJpaEntity}.
 */
@Component
public class AlertJpaMapper {

    /**
     * Converts a domain anomaly alert to a JPA entity for persistence.
     *
     * @param alert the domain alert
     * @return the corresponding JPA entity
     */
    public AnomalyAlertJpaEntity toJpa(AnomalyAlert alert) {
        return AnomalyAlertJpaEntity.builder()
                .id(alert.getId())
                .userId(alert.getUserId())
                .metricId(alert.getMetricId())
                .severity(alert.getSeverity().name())
                .message(alert.getMessage())
                .detectedAt(alert.getDetectedAt())
                .acknowledged(alert.isAcknowledged())
                .build();
    }

    /**
     * Converts a JPA entity back to the domain anomaly alert.
     *
     * @param entity the JPA entity
     * @return the corresponding domain alert
     */
    public AnomalyAlert toDomain(AnomalyAlertJpaEntity entity) {
        return AnomalyAlert.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .metricId(entity.getMetricId())
                .severity(Severity.valueOf(entity.getSeverity()))
                .message(entity.getMessage())
                .detectedAt(entity.getDetectedAt())
                .acknowledged(entity.isAcknowledged())
                .build();
    }
}

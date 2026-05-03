package com.healthtracker.processor.infrastructure.adapter.output.persistence;

import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import org.springframework.stereotype.Component;

/**
 * Manual mapper between the domain {@link HealthMetric} entity
 * and the JPA {@link HealthMetricJpaEntity}.
 */
@Component
public class HealthMetricJpaMapper {

    /**
     * Converts a domain health metric to a JPA entity for persistence.
     *
     * @param metric the domain metric
     * @return the corresponding JPA entity
     */
    public HealthMetricJpaEntity toJpa(HealthMetric metric) {
        return HealthMetricJpaEntity.builder()
                .id(metric.getId())
                .userId(metric.getUserId())
                .metricType(metric.getMetricType().name())
                .value(metric.getValue())
                .unit(metric.getUnit())
                .recordedAt(metric.getRecordedAt())
                .receivedAt(metric.getReceivedAt())
                .sourceDevice(metric.getSourceDevice())
                .build();
    }

    /**
     * Converts a JPA entity back to the domain health metric.
     *
     * @param entity the JPA entity
     * @return the corresponding domain metric
     */
    public HealthMetric toDomain(HealthMetricJpaEntity entity) {
        return HealthMetric.builder()
                .id(entity.getId())
                .userId(entity.getUserId())
                .metricType(MetricType.valueOf(entity.getMetricType()))
                .value(entity.getValue())
                .unit(entity.getUnit())
                .recordedAt(entity.getRecordedAt())
                .receivedAt(entity.getReceivedAt())
                .sourceDevice(entity.getSourceDevice())
                .build();
    }
}

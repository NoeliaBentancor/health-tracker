package com.healthtracker.processor.infrastructure.adapter.input.rest.mapper;

import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.infrastructure.adapter.input.rest.dto.MetricResponse;
import org.springframework.stereotype.Component;

/**
 * Manual mapper between domain {@link HealthMetric} and REST {@link MetricResponse}.
 */
@Component
public class MetricResponseMapper {

    /**
     * Converts a domain health metric to a REST response DTO.
     *
     * @param metric the domain metric
     * @return the REST response DTO
     */
    public MetricResponse toResponse(HealthMetric metric) {
        return new MetricResponse(
                metric.getId(),
                metric.getUserId(),
                metric.getMetricType().name(),
                metric.getValue(),
                metric.getUnit(),
                metric.getRecordedAt(),
                metric.getReceivedAt(),
                metric.getSourceDevice()
        );
    }
}

package com.healthtracker.processor.infrastructure.adapter.input.rest.mapper;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.infrastructure.adapter.input.rest.dto.AlertResponse;
import org.springframework.stereotype.Component;

/**
 * Manual mapper between domain {@link AnomalyAlert} and REST {@link AlertResponse}.
 */
@Component
public class AlertResponseMapper {

    /**
     * Converts a domain anomaly alert to a REST response DTO.
     *
     * @param alert the domain alert
     * @return the REST response DTO
     */
    public AlertResponse toResponse(AnomalyAlert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getUserId(),
                alert.getMetricId(),
                alert.getSeverity().name(),
                alert.getMessage(),
                alert.getDetectedAt(),
                alert.isAcknowledged()
        );
    }
}

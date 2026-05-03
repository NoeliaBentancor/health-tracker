package com.healthtracker.processor.domain.port.input;

import com.healthtracker.processor.domain.model.HealthMetric;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Input port for querying persisted health metrics.
 */
public interface QueryMetricsUseCase {

    /**
     * Finds all metrics for a user within the given time range.
     *
     * @param userId the user identifier
     * @param from   inclusive start of time range
     * @param to     inclusive end of time range
     * @return list of matching metrics ordered by recordedAt descending
     */
    List<HealthMetric> findByUserId(String userId, Instant from, Instant to);

    /**
     * Finds a single metric by its unique identifier.
     *
     * @param id the metric UUID
     * @return optional containing the metric if found
     */
    Optional<HealthMetric> findById(UUID id);
}

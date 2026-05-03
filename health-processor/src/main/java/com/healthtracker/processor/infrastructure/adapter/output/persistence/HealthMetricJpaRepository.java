package com.healthtracker.processor.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for health metrics persistence.
 */
@Repository
public interface HealthMetricJpaRepository extends JpaRepository<HealthMetricJpaEntity, UUID> {

    /**
     * Finds all metrics for a user within the given time range, ordered by recordedAt descending.
     */
    @Query("SELECT m FROM HealthMetricJpaEntity m " +
           "WHERE m.userId = :userId AND m.recordedAt >= :from AND m.recordedAt <= :to " +
           "ORDER BY m.recordedAt DESC")
    List<HealthMetricJpaEntity> findByUserIdAndRecordedAtBetween(
            @Param("userId") String userId,
            @Param("from") Instant from,
            @Param("to") Instant to);

    /**
     * Calculates the average value for a given user, metric type, and time range.
     * Used for HRV trend analysis in anomaly detection.
     */
    @Query("SELECT AVG(m.value) FROM HealthMetricJpaEntity m " +
           "WHERE m.userId = :userId AND m.metricType = :metricType " +
           "AND m.recordedAt >= :from AND m.recordedAt <= :to")
    Double findAverageValueByUserIdAndMetricTypeAndRecordedAtBetween(
            @Param("userId") String userId,
            @Param("metricType") String metricType,
            @Param("from") Instant from,
            @Param("to") Instant to);
}

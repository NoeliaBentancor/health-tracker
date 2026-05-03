package com.healthtracker.processor.infrastructure.adapter.output.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for anomaly alerts persistence.
 */
@Repository
public interface AnomalyAlertJpaRepository extends JpaRepository<AnomalyAlertJpaEntity, UUID> {

    /**
     * Finds all alerts for a user ordered by detectedAt descending.
     */
    @Query("SELECT a FROM AnomalyAlertJpaEntity a WHERE a.userId = :userId ORDER BY a.detectedAt DESC")
    List<AnomalyAlertJpaEntity> findByUserIdOrderByDetectedAtDesc(@Param("userId") String userId);

    /**
     * Counts unacknowledged alerts for a user.
     */
    @Query("SELECT COUNT(a) FROM AnomalyAlertJpaEntity a WHERE a.userId = :userId AND a.acknowledged = false")
    long countUnacknowledgedByUserId(@Param("userId") String userId);
}

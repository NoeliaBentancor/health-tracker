package com.healthtracker.processor.application.usecase;

import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.port.input.QueryMetricsUseCase;
import com.healthtracker.processor.domain.port.output.MetricRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service implementing metric queries.
 */
@Service
@RequiredArgsConstructor
public class QueryMetricsUseCaseImpl implements QueryMetricsUseCase {

    private static final Logger log = LoggerFactory.getLogger(QueryMetricsUseCaseImpl.class);

    private final MetricRepositoryPort metricRepositoryPort;

    @Override
    @Transactional(readOnly = true)
    public List<HealthMetric> findByUserId(String userId, Instant from, Instant to) {
        log.debug("Querying metrics: userId={}, from={}, to={}", userId, from, to);
        List<HealthMetric> metrics = metricRepositoryPort.findByUserId(userId, from, to);
        log.debug("Found {} metrics for userId={}", metrics.size(), userId);
        return metrics;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<HealthMetric> findById(UUID id) {
        log.debug("Querying metric by id={}", id);
        return metricRepositoryPort.findById(id);
    }
}

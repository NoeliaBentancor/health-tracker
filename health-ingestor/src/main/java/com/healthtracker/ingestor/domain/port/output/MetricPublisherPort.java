package com.healthtracker.ingestor.domain.port.output;

import com.healthtracker.ingestor.domain.model.HealthMetric;

/**
 * Output port for publishing health metrics to an external messaging system.
 */
public interface MetricPublisherPort {

    /**
     * Publishes a validated health metric for downstream processing.
     *
     * @param metric the domain metric to publish
     */
    void publish(HealthMetric metric);
}

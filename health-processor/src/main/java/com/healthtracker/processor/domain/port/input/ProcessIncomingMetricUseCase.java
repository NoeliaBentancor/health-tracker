package com.healthtracker.processor.domain.port.input;

import com.healthtracker.processor.domain.model.HealthMetric;

/**
 * Input port for processing an incoming health metric from Kafka.
 */
public interface ProcessIncomingMetricUseCase {

    /**
     * Persists the metric, runs anomaly detection, and notifies on alerts.
     *
     * @param metric the domain metric to process
     */
    void process(HealthMetric metric);
}

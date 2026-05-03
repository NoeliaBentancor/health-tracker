package com.healthtracker.processor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Health Processor microservice.
 * Consumes health metrics from Kafka, detects anomalies, persists results,
 * and exposes REST + WebSocket APIs for downstream consumers.
 */
@SpringBootApplication
public class HealthProcessorApplication {

    public static void main(String[] args) {
        SpringApplication.run(HealthProcessorApplication.class, args);
    }
}

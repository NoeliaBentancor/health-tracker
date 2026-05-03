package com.healthtracker.ingestor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Health Ingestor microservice.
 * Receives health metrics from the Health Auto Export iOS app and publishes them to Kafka.
 */
@SpringBootApplication
public class HealthIngestorApplication {

    public static void main(String[] args) {
        SpringApplication.run(HealthIngestorApplication.class, args);
    }
}

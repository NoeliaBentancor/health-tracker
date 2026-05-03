package com.healthtracker.processor.domain.exception;

/**
 * Thrown when a health metric cannot be processed due to a business rule violation.
 */
public class MetricProcessingException extends RuntimeException {

    public MetricProcessingException(String message) {
        super(message);
    }

    public MetricProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}

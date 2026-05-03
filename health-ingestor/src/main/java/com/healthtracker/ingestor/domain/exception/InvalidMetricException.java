package com.healthtracker.ingestor.domain.exception;

/**
 * Thrown when a health metric fails domain validation rules.
 */
public class InvalidMetricException extends RuntimeException {

    public InvalidMetricException(String message) {
        super(message);
    }

    public InvalidMetricException(String message, Throwable cause) {
        super(message, cause);
    }
}

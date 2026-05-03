package com.healthtracker.processor.domain.exception;

/**
 * Thrown when a requested resource (metric, alert, user) is not found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

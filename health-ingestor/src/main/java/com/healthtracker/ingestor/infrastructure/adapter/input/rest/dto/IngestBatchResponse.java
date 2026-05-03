package com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto;

/**
 * Response returned after successfully ingesting a batch of health metrics.
 */
public record IngestBatchResponse(
        int ingestedCount,
        int skippedCount,
        String message
) {}

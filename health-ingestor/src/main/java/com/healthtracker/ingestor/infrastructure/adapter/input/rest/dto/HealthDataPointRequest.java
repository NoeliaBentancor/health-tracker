package com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Individual timestamped data point from the Health Auto Export iOS app.
 */
public record HealthDataPointRequest(
        @JsonProperty("date") String date,
        @JsonProperty("qty") double qty,
        @JsonProperty("source") String source
) {}

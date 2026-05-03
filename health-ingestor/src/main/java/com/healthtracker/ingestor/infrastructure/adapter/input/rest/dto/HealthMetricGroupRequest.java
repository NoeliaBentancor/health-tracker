package com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * A named group of health metric data points from Health Auto Export.
 * Example: { "name": "Heart Rate", "units": "bpm", "data": [...] }
 */
public record HealthMetricGroupRequest(
        @JsonProperty("name")
        @NotBlank(message = "Metric name must not be blank")
        String name,

        @JsonProperty("units")
        String units,

        @JsonProperty("data")
        @Valid
        List<HealthDataPointRequest> data
) {}

package com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Top-level batch payload sent by the Health Auto Export iOS app.
 */
public record IngestBatchRequest(
        @JsonProperty("userId")
        @NotBlank(message = "userId must not be blank")
        String userId,

        @JsonProperty("data")
        @NotNull(message = "data list must not be null")
        @Valid
        List<HealthMetricGroupRequest> data
) {}

package com.healthtracker.processor.infrastructure.adapter.input.rest;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.UserSummary;
import com.healthtracker.processor.domain.port.input.QueryAlertsUseCase;
import com.healthtracker.processor.domain.port.input.QueryMetricsUseCase;
import com.healthtracker.processor.infrastructure.adapter.input.rest.dto.AlertResponse;
import com.healthtracker.processor.infrastructure.adapter.input.rest.dto.MetricResponse;
import com.healthtracker.processor.infrastructure.adapter.input.rest.dto.UserSummaryResponse;
import com.healthtracker.processor.infrastructure.adapter.input.rest.mapper.AlertResponseMapper;
import com.healthtracker.processor.infrastructure.adapter.input.rest.mapper.MetricResponseMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Health Metrics Query", description = "Query persisted health metrics, alerts, and user summaries")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Validated
public class MetricQueryController {

  private static final Logger log = LoggerFactory.getLogger(MetricQueryController.class);

  private final QueryMetricsUseCase queryMetricsUseCase;
  private final QueryAlertsUseCase queryAlertsUseCase;
  private final MetricResponseMapper metricResponseMapper;
  private final AlertResponseMapper alertResponseMapper;

  @Operation(summary = "Get metrics for a user within a time range")
  @GetMapping("/metrics")
  public ResponseEntity<List<MetricResponse>> getMetrics(
      @RequestParam @NotBlank String userId,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {

    Instant effectiveFrom = from != null ? from : Instant.EPOCH;
    Instant effectiveTo = to != null ? to : Instant.now();

    List<HealthMetric> metrics =
        queryMetricsUseCase.findByUserId(userId, effectiveFrom, effectiveTo);
    return ResponseEntity.ok(
        metrics.stream().map(metricResponseMapper::toResponse).collect(Collectors.toList()));
  }

  @Operation(summary = "Get all anomaly alerts for a user")
  @GetMapping("/alerts")
  public ResponseEntity<List<AlertResponse>> getAlerts(@RequestParam @NotBlank String userId) {
    List<AnomalyAlert> alerts = queryAlertsUseCase.findAlertsByUserId(userId);
    return ResponseEntity.ok(
        alerts.stream().map(alertResponseMapper::toResponse).collect(Collectors.toList()));
  }

  @Operation(summary = "Acknowledge a specific anomaly alert")
  @PatchMapping("/alerts/{id}/acknowledge")
  public ResponseEntity<AlertResponse> acknowledgeAlert(@PathVariable UUID id) {
    log.info("Acknowledging alert: id={}", id);
    AnomalyAlert acknowledged = queryAlertsUseCase.acknowledgeAlert(id);
    return ResponseEntity.ok(alertResponseMapper.toResponse(acknowledged));
  }

  @Operation(summary = "Get aggregated health activity summary for a user")
  @GetMapping("/users/{userId}/summary")
  public ResponseEntity<UserSummaryResponse> getUserSummary(
      @PathVariable @NotBlank String userId) {
    UserSummary summary = queryAlertsUseCase.getSummary(userId);
    return ResponseEntity.ok(
        new UserSummaryResponse(
            summary.userId(),
            summary.totalMetricsCount(),
            summary.unacknowledgedAlertsCount(),
            summary.latestMetricTimestamp()));
  }
}

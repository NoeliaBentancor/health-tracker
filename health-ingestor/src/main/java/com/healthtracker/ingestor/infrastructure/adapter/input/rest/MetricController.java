package com.healthtracker.ingestor.infrastructure.adapter.input.rest;

import com.healthtracker.ingestor.domain.exception.InvalidMetricException;
import com.healthtracker.ingestor.domain.model.IngestMetricCommand;
import com.healthtracker.ingestor.domain.port.input.IngestMetricUseCase;
import com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto.IngestBatchRequest;
import com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto.IngestBatchResponse;
import com.healthtracker.ingestor.infrastructure.adapter.input.rest.mapper.IngestRequestMapper;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Metrics Ingestion", description = "Accepts health metric batches from Health Auto Export iOS")
@RestController
@RequestMapping("/api/v1/metrics")
@RequiredArgsConstructor
public class MetricController {

  private static final Logger log = LoggerFactory.getLogger(MetricController.class);

  private final IngestMetricUseCase ingestMetricUseCase;
  private final IngestRequestMapper ingestRequestMapper;

  @Operation(
      summary = "Ingest a batch of health metrics",
      description = "Validates all metrics first; rejects the entire batch on any validation error.")
  @PostMapping
  @RateLimiter(name = "ingestBatch")
  public ResponseEntity<?> ingestBatch(@Valid @RequestBody IngestBatchRequest request) {
    log.info(
        "Received batch: userId={}, groups={}",
        request.userId(),
        request.data() != null ? request.data().size() : 0);

    List<IngestMetricCommand> allCommands = new ArrayList<>();
    if (request.data() != null) {
      for (var group : request.data()) {
        allCommands.addAll(ingestRequestMapper.toCommands(request.userId(), group));
      }
    }

    // Validate entire batch first — fail-fast with per-metric error details
    List<String> validationErrors = new ArrayList<>();
    for (int i = 0; i < allCommands.size(); i++) {
      try {
        ingestMetricUseCase.validateOnly(allCommands.get(i));
      } catch (InvalidMetricException e) {
        validationErrors.add("[" + i + "] " + e.getMessage());
      }
    }
    if (!validationErrors.isEmpty()) {
      ProblemDetail problem =
          ProblemDetail.forStatusAndDetail(
              HttpStatus.UNPROCESSABLE_ENTITY,
              validationErrors.size() + " metric(s) failed validation");
      problem.setTitle("Batch Validation Failed");
      problem.setProperty("errors", validationErrors);
      return ResponseEntity.unprocessableEntity().body(problem);
    }

    // All valid — publish the batch
    int ingested = 0;
    for (IngestMetricCommand command : allCommands) {
      ingestMetricUseCase.ingest(command);
      ingested++;
    }

    log.info("Batch ingested: userId={}, count={}", request.userId(), ingested);
    return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(new IngestBatchResponse(ingested, 0, "Successfully ingested " + ingested + " metrics"));
  }
}

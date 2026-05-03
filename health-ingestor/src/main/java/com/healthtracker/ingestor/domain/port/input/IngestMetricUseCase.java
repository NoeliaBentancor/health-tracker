package com.healthtracker.ingestor.domain.port.input;

import com.healthtracker.ingestor.domain.model.IngestMetricCommand;

/** Input port for ingesting health metrics. */
public interface IngestMetricUseCase {

  /**
   * Validates the command without publishing — used for batch pre-validation.
   *
   * @throws com.healthtracker.ingestor.domain.exception.InvalidMetricException on invalid input
   */
  void validateOnly(IngestMetricCommand command);

  /**
   * Validates and publishes a health metric command.
   *
   * @throws com.healthtracker.ingestor.domain.exception.InvalidMetricException on invalid input
   */
  void ingest(IngestMetricCommand command);
}

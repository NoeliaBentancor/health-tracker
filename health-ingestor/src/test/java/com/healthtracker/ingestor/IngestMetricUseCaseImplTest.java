package com.healthtracker.ingestor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.healthtracker.ingestor.application.usecase.IngestMetricUseCaseImpl;
import com.healthtracker.ingestor.domain.exception.InvalidMetricException;
import com.healthtracker.ingestor.domain.model.HealthMetric;
import com.healthtracker.ingestor.domain.model.IngestMetricCommand;
import com.healthtracker.ingestor.domain.model.MetricType;
import com.healthtracker.ingestor.domain.port.output.MetricPublisherPort;
import com.healthtracker.ingestor.domain.service.MetricValidationService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("IngestMetricUseCaseImpl")
class IngestMetricUseCaseImplTest {

  @Spy private MetricValidationService metricValidationService;

  @Mock private MetricPublisherPort metricPublisherPort;

  private IngestMetricUseCaseImpl useCase;

  @BeforeEach
  void setUp() {
    useCase = new IngestMetricUseCaseImpl(metricValidationService, metricPublisherPort);
  }

  @Test
  @DisplayName("should validate, create domain object, and publish when command is valid")
  void shouldPublishWhenValid() {
    Instant now = Instant.parse("2024-01-15T10:30:00Z");
    UUID externalId = UUID.randomUUID();
    IngestMetricCommand command =
        new IngestMetricCommand(
            externalId, "user-123", MetricType.HEART_RATE, 75.0, "bpm", now, "Apple Watch");

    useCase.ingest(command);

    verify(metricValidationService, times(1)).validate(command);

    ArgumentCaptor<HealthMetric> captor = ArgumentCaptor.forClass(HealthMetric.class);
    verify(metricPublisherPort, times(1)).publish(captor.capture());

    HealthMetric published = captor.getValue();
    assertThat(published.externalId()).isEqualTo(externalId);
    assertThat(published.userId()).isEqualTo("user-123");
    assertThat(published.metricType()).isEqualTo(MetricType.HEART_RATE);
    assertThat(published.value()).isEqualTo(75.0);
    assertThat(published.unit()).isEqualTo("bpm");
    assertThat(published.recordedAt()).isEqualTo(now);
    assertThat(published.sourceDevice()).isEqualTo("Apple Watch");
  }

  @Test
  @DisplayName("should throw InvalidMetricException and not publish when validation fails")
  void shouldNotPublishWhenValidationFails() {
    IngestMetricCommand invalidCommand =
        new IngestMetricCommand(
            UUID.randomUUID(),
            "user-123",
            MetricType.HEART_RATE,
            350.0,
            "bpm",
            Instant.now(),
            "Apple Watch");

    assertThatThrownBy(() -> useCase.ingest(invalidCommand))
        .isInstanceOf(InvalidMetricException.class);

    verify(metricPublisherPort, never()).publish(any());
  }

  @Test
  @DisplayName("should throw when userId is blank and not publish")
  void shouldNotPublishWhenUserIdBlank() {
    IngestMetricCommand command =
        new IngestMetricCommand(
            UUID.randomUUID(), "", MetricType.STEPS, 1000.0, "steps", Instant.now(), "iPhone");

    assertThatThrownBy(() -> useCase.ingest(command))
        .isInstanceOf(InvalidMetricException.class)
        .hasMessageContaining("userId");

    verifyNoInteractions(metricPublisherPort);
  }

  @Test
  @DisplayName("should propagate publisher exceptions")
  void shouldPropagatePublisherException() {
    IngestMetricCommand command =
        new IngestMetricCommand(
            UUID.randomUUID(),
            "user-123",
            MetricType.SPO2,
            98.0,
            "%",
            Instant.now(),
            "Apple Watch");
    doThrow(new RuntimeException("Kafka unavailable")).when(metricPublisherPort).publish(any());

    assertThatThrownBy(() -> useCase.ingest(command))
        .isInstanceOf(RuntimeException.class)
        .hasMessage("Kafka unavailable");
  }
}

package com.healthtracker.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.healthtracker.processor.application.usecase.ProcessIncomingMetricUseCaseImpl;
import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import com.healthtracker.processor.domain.model.Severity;
import com.healthtracker.processor.domain.port.output.AlertNotifierPort;
import com.healthtracker.processor.domain.port.output.AlertRepositoryPort;
import com.healthtracker.processor.domain.port.output.MetricRepositoryPort;
import com.healthtracker.processor.domain.service.AnomalyDetector;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProcessIncomingMetricUseCaseImpl")
class ProcessIncomingMetricUseCaseImplTest {

  @Mock private MetricRepositoryPort metricRepositoryPort;
  @Mock private AlertRepositoryPort alertRepositoryPort;
  @Mock private AlertNotifierPort alertNotifierPort;
  @Mock private AnomalyDetector anomalyDetector;

  private final Clock clock = Clock.fixed(Instant.parse("2024-01-15T10:00:00Z"), ZoneOffset.UTC);

  private ProcessIncomingMetricUseCaseImpl useCase;

  @BeforeEach
  void setUp() {
    useCase =
        new ProcessIncomingMetricUseCaseImpl(
            metricRepositoryPort,
            alertRepositoryPort,
            alertNotifierPort,
            anomalyDetector,
            new SimpleMeterRegistry(),
            clock);
  }

  private HealthMetric buildMetric(MetricType type, double value) {
    return HealthMetric.builder()
        .id(UUID.randomUUID())
        .userId("user-123")
        .metricType(type)
        .value(value)
        .unit("bpm")
        .recordedAt(Instant.now())
        .receivedAt(Instant.now())
        .sourceDevice("Apple Watch")
        .build();
  }

  @Test
  @DisplayName("should persist metric, run anomaly detection, save and notify alerts")
  void shouldSaveMetricAndProcessAlerts() {
    HealthMetric incoming = buildMetric(MetricType.HEART_RATE, 185.0);
    when(metricRepositoryPort.saveIfAbsent(incoming)).thenReturn(true);

    AnomalyAlert alert =
        AnomalyAlert.builder()
            .id(UUID.randomUUID())
            .userId("user-123")
            .metricId(incoming.getId())
            .severity(Severity.HIGH)
            .message("Heart rate critically elevated: 185.0 bpm")
            .detectedAt(Instant.now())
            .acknowledged(false)
            .build();

    when(anomalyDetector.detect(eq(incoming), any(OptionalDouble.class)))
        .thenReturn(List.of(alert));
    when(alertRepositoryPort.save(alert)).thenReturn(alert);

    useCase.process(incoming);

    verify(metricRepositoryPort).saveIfAbsent(incoming);
    verify(anomalyDetector).detect(eq(incoming), any(OptionalDouble.class));
    verify(alertRepositoryPort).save(alert);
    verify(alertNotifierPort).notify(alert);
  }

  @Test
  @DisplayName("should skip anomaly detection when metric is a duplicate")
  void shouldSkipProcessingForDuplicate() {
    HealthMetric incoming = buildMetric(MetricType.HEART_RATE, 185.0);
    when(metricRepositoryPort.saveIfAbsent(incoming)).thenReturn(false);

    useCase.process(incoming);

    verify(metricRepositoryPort).saveIfAbsent(incoming);
    verifyNoInteractions(anomalyDetector);
    verifyNoInteractions(alertRepositoryPort);
    verifyNoInteractions(alertNotifierPort);
  }

  @Test
  @DisplayName("should not call alert repo or notifier when no anomalies detected")
  void shouldNotSaveAlertWhenNoAnomalies() {
    HealthMetric incoming = buildMetric(MetricType.HEART_RATE, 75.0);
    when(metricRepositoryPort.saveIfAbsent(incoming)).thenReturn(true);
    when(anomalyDetector.detect(eq(incoming), any(OptionalDouble.class))).thenReturn(List.of());

    useCase.process(incoming);

    verify(anomalyDetector).detect(eq(incoming), any(OptionalDouble.class));
    verifyNoInteractions(alertRepositoryPort);
    verifyNoInteractions(alertNotifierPort);
  }

  @Test
  @DisplayName("should fetch 7-day HRV average when metric type is HRV")
  void shouldFetchHrvAverageForHrvMetric() {
    HealthMetric incoming = buildMetric(MetricType.HRV, 30.0);
    when(metricRepositoryPort.saveIfAbsent(incoming)).thenReturn(true);
    when(metricRepositoryPort.findAverageValueByUserIdAndMetricType(
            eq("user-123"), eq(MetricType.HRV), any(Instant.class), any(Instant.class)))
        .thenReturn(OptionalDouble.of(50.0));
    when(anomalyDetector.detect(eq(incoming), any(OptionalDouble.class))).thenReturn(List.of());

    useCase.process(incoming);

    verify(metricRepositoryPort)
        .findAverageValueByUserIdAndMetricType(
            eq("user-123"), eq(MetricType.HRV), any(Instant.class), any(Instant.class));
  }

  @Test
  @DisplayName("should NOT fetch HRV average for non-HRV metrics")
  void shouldNotFetchHrvAverageForNonHrvMetrics() {
    HealthMetric incoming = buildMetric(MetricType.STEPS, 5000.0);
    when(metricRepositoryPort.saveIfAbsent(incoming)).thenReturn(true);
    when(anomalyDetector.detect(eq(incoming), any(OptionalDouble.class))).thenReturn(List.of());

    useCase.process(incoming);

    verify(metricRepositoryPort, never())
        .findAverageValueByUserIdAndMetricType(any(), any(), any(), any());
  }

  @Test
  @DisplayName("should save multiple alerts when multiple anomalies detected")
  void shouldSaveMultipleAlerts() {
    HealthMetric incoming = buildMetric(MetricType.HEART_RATE, 185.0);
    when(metricRepositoryPort.saveIfAbsent(incoming)).thenReturn(true);

    AnomalyAlert alert1 =
        AnomalyAlert.builder()
            .id(UUID.randomUUID())
            .userId("user-123")
            .metricId(incoming.getId())
            .severity(Severity.HIGH)
            .message("Alert 1")
            .detectedAt(Instant.now())
            .build();
    AnomalyAlert alert2 =
        AnomalyAlert.builder()
            .id(UUID.randomUUID())
            .userId("user-123")
            .metricId(incoming.getId())
            .severity(Severity.MEDIUM)
            .message("Alert 2")
            .detectedAt(Instant.now())
            .build();

    when(anomalyDetector.detect(eq(incoming), any(OptionalDouble.class)))
        .thenReturn(List.of(alert1, alert2));
    when(alertRepositoryPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

    useCase.process(incoming);

    ArgumentCaptor<AnomalyAlert> captor = ArgumentCaptor.forClass(AnomalyAlert.class);
    verify(alertRepositoryPort, times(2)).save(captor.capture());
    verify(alertNotifierPort, times(2)).notify(any());

    assertThat(captor.getAllValues())
        .extracting(AnomalyAlert::getMessage)
        .containsExactlyInAnyOrder("Alert 1", "Alert 2");
  }
}

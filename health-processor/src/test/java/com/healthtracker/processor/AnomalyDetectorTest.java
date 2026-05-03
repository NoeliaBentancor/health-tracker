package com.healthtracker.processor;

import static org.assertj.core.api.Assertions.assertThat;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import com.healthtracker.processor.domain.model.Severity;
import com.healthtracker.processor.domain.service.AnomalyDetector;
import com.healthtracker.processor.domain.service.AnomalyThresholds;
import com.healthtracker.processor.domain.service.AnomalyThresholds.HeartRateThresholds;
import com.healthtracker.processor.domain.service.AnomalyThresholds.HrvThresholds;
import com.healthtracker.processor.domain.service.AnomalyThresholds.Spo2Thresholds;
import com.healthtracker.processor.domain.service.rules.HighHeartRateRule;
import com.healthtracker.processor.domain.service.rules.HrvDropRule;
import com.healthtracker.processor.domain.service.rules.LowHeartRateRule;
import com.healthtracker.processor.domain.service.rules.LowSpO2Rule;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("AnomalyDetector")
class AnomalyDetectorTest {

  private AnomalyDetector detector;

  /** Deterministic clock and sequential IDs for reproducible tests. */
  private static final Clock FIXED_CLOCK =
      Clock.fixed(Instant.parse("2024-01-15T10:00:00Z"), ZoneOffset.UTC);

  private static final AtomicInteger idSeq = new AtomicInteger(0);

  @BeforeEach
  void setUp() {
    AnomalyThresholds thresholds =
        new AnomalyThresholds(
            new HeartRateThresholds(180.0, 40.0),
            new Spo2Thresholds(92.0),
            new HrvThresholds(30.0));

    // Deterministic IdGenerator for tests
    var ids = (com.healthtracker.processor.domain.port.output.IdGenerator)
        () -> new UUID(0, idSeq.incrementAndGet());

    detector =
        new AnomalyDetector(
            List.of(
                new HighHeartRateRule(thresholds, FIXED_CLOCK, ids),
                new LowHeartRateRule(thresholds, FIXED_CLOCK, ids),
                new LowSpO2Rule(thresholds, FIXED_CLOCK, ids),
                new HrvDropRule(thresholds, FIXED_CLOCK, ids)));
  }

  private HealthMetric metric(MetricType type, double value) {
    return HealthMetric.builder()
        .id(UUID.randomUUID())
        .userId("user-1")
        .metricType(type)
        .value(value)
        .unit("unit")
        .recordedAt(Instant.now())
        .receivedAt(Instant.now())
        .sourceDevice("Apple Watch")
        .build();
  }

  @Nested
  @DisplayName("Heart Rate Anomaly Detection")
  class HeartRateTests {

    @ParameterizedTest
    @ValueSource(doubles = {181.0, 200.0, 250.0})
    void shouldDetectHighSeverityWhenHeartRateAbove180(double value) {
      List<AnomalyAlert> alerts =
          detector.detect(metric(MetricType.HEART_RATE, value), OptionalDouble.empty());

      assertThat(alerts).hasSize(1);
      assertThat(alerts.get(0).getSeverity()).isEqualTo(Severity.HIGH);
      assertThat(alerts.get(0).getMessage()).contains("elevated");
      assertThat(alerts.get(0).getUserId()).isEqualTo("user-1");
      assertThat(alerts.get(0).getDetectedAt()).isEqualTo(FIXED_CLOCK.instant());
    }

    @ParameterizedTest
    @ValueSource(doubles = {39.0, 30.0, 20.0})
    void shouldDetectHighSeverityWhenHeartRateBelow40(double value) {
      List<AnomalyAlert> alerts =
          detector.detect(metric(MetricType.HEART_RATE, value), OptionalDouble.empty());

      assertThat(alerts).hasSize(1);
      assertThat(alerts.get(0).getSeverity()).isEqualTo(Severity.HIGH);
      assertThat(alerts.get(0).getMessage()).contains("low");
    }

    @Test
    void shouldReturnBoundaryValueOf180WithNoAlert() {
      assertThat(
              detector.detect(metric(MetricType.HEART_RATE, 180.0), OptionalDouble.empty()))
          .isEmpty();
    }

    @Test
    void shouldReturnBoundaryValueOf40WithNoAlert() {
      assertThat(
              detector.detect(metric(MetricType.HEART_RATE, 40.0), OptionalDouble.empty()))
          .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(doubles = {60.0, 80.0, 120.0, 150.0, 179.0})
    void shouldNotDetectAnomalyForNormalHeartRate(double value) {
      assertThat(
              detector.detect(metric(MetricType.HEART_RATE, value), OptionalDouble.empty()))
          .isEmpty();
    }
  }

  @Nested
  @DisplayName("SpO2 Anomaly Detection")
  class Spo2Tests {

    @ParameterizedTest
    @ValueSource(doubles = {91.9, 85.0, 70.0})
    void shouldDetectMediumSeverityWhenSpo2Below92(double value) {
      List<AnomalyAlert> alerts =
          detector.detect(metric(MetricType.SPO2, value), OptionalDouble.empty());

      assertThat(alerts).hasSize(1);
      assertThat(alerts.get(0).getSeverity()).isEqualTo(Severity.MEDIUM);
      assertThat(alerts.get(0).getMessage()).containsIgnoringCase("oxygen");
    }

    @Test
    void shouldReturnBoundaryValueOf92WithNoAlert() {
      assertThat(detector.detect(metric(MetricType.SPO2, 92.0), OptionalDouble.empty()))
          .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(doubles = {92.0, 95.0, 99.0, 100.0})
    void shouldNotDetectAnomalyForNormalSpo2(double value) {
      assertThat(detector.detect(metric(MetricType.SPO2, value), OptionalDouble.empty()))
          .isEmpty();
    }
  }

  @Nested
  @DisplayName("HRV Anomaly Detection")
  class HrvTests {

    @Test
    void shouldDetectMediumSeverityWhenHrvDropsMoreThan30PercentBelowAverage() {
      List<AnomalyAlert> alerts =
          detector.detect(metric(MetricType.HRV, 34.0), OptionalDouble.of(50.0));

      assertThat(alerts).hasSize(1);
      assertThat(alerts.get(0).getSeverity()).isEqualTo(Severity.MEDIUM);
      assertThat(alerts.get(0).getMessage()).containsIgnoringCase("HRV");
      assertThat(alerts.get(0).getMessage()).containsIgnoringCase("average");
    }

    @Test
    void shouldNotDetectAnomalyWhenHrvDropIsExactly30Percent() {
      assertThat(detector.detect(metric(MetricType.HRV, 35.0), OptionalDouble.of(50.0)))
          .isEmpty();
    }

    @Test
    void shouldNotDetectAnomalyWhenNoAverageAvailable() {
      assertThat(detector.detect(metric(MetricType.HRV, 30.0), OptionalDouble.empty()))
          .isEmpty();
    }

    @Test
    void shouldNotDetectAnomalyWhenHrvIsAboveAverage() {
      assertThat(detector.detect(metric(MetricType.HRV, 70.0), OptionalDouble.of(50.0)))
          .isEmpty();
    }

    @Test
    void shouldNotDetectAnomalyWhenAverageIsZero() {
      assertThat(detector.detect(metric(MetricType.HRV, 0.0), OptionalDouble.of(0.0))).isEmpty();
    }
  }

  @Nested
  @DisplayName("Non-alertable Metric Types")
  class NonAlertableTests {

    @Test
    void shouldReturnNoAlertsForSteps() {
      assertThat(detector.detect(metric(MetricType.STEPS, 0.0), OptionalDouble.empty())).isEmpty();
    }

    @Test
    void shouldReturnNoAlertsForCalories() {
      assertThat(detector.detect(metric(MetricType.CALORIES, 0.0), OptionalDouble.empty()))
          .isEmpty();
    }
  }
}

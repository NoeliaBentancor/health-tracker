package com.healthtracker.processor;

import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.model.HealthMetric;
import com.healthtracker.processor.domain.model.MetricType;
import com.healthtracker.processor.domain.model.Severity;
import com.healthtracker.processor.domain.service.AnomalyDetector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AnomalyDetector")
class AnomalyDetectorTest {

    private AnomalyDetector detector;

    @BeforeEach
    void setUp() {
        detector = new AnomalyDetector();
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
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.HEART_RATE, value), OptionalDouble.empty());

            assertThat(alerts).hasSize(1);
            AnomalyAlert alert = alerts.get(0);
            assertThat(alert.getSeverity()).isEqualTo(Severity.HIGH);
            assertThat(alert.getMessage()).contains("elevated");
            assertThat(alert.getUserId()).isEqualTo("user-1");
        }

        @ParameterizedTest
        @ValueSource(doubles = {39.0, 30.0, 20.0})
        void shouldDetectHighSeverityWhenHeartRateBelow40(double value) {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.HEART_RATE, value), OptionalDouble.empty());

            assertThat(alerts).hasSize(1);
            AnomalyAlert alert = alerts.get(0);
            assertThat(alert.getSeverity()).isEqualTo(Severity.HIGH);
            assertThat(alert.getMessage()).contains("low");
        }

        @Test
        void shouldReturnBoundaryValueOf180WithNoAlert() {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.HEART_RATE, 180.0), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }

        @Test
        void shouldReturnBoundaryValueOf40WithNoAlert() {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.HEART_RATE, 40.0), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(doubles = {60.0, 80.0, 120.0, 150.0, 179.0})
        void shouldNotDetectAnomalyForNormalHeartRate(double value) {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.HEART_RATE, value), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }
    }

    @Nested
    @DisplayName("SpO2 Anomaly Detection")
    class Spo2Tests {

        @ParameterizedTest
        @ValueSource(doubles = {91.9, 85.0, 70.0})
        void shouldDetectMediumSeverityWhenSpo2Below92(double value) {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.SPO2, value), OptionalDouble.empty());

            assertThat(alerts).hasSize(1);
            AnomalyAlert alert = alerts.get(0);
            assertThat(alert.getSeverity()).isEqualTo(Severity.MEDIUM);
            assertThat(alert.getMessage()).containsIgnoringCase("oxygen");
        }

        @Test
        void shouldReturnBoundaryValueOf92WithNoAlert() {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.SPO2, 92.0), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(doubles = {92.0, 95.0, 99.0, 100.0})
        void shouldNotDetectAnomalyForNormalSpo2(double value) {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.SPO2, value), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }
    }

    @Nested
    @DisplayName("HRV Anomaly Detection")
    class HrvTests {

        @Test
        void shouldDetectMediumSeverityWhenHrvDropsMoreThan30PercentBelowAverage() {
            double average = 50.0;
            double current = 34.0; // 32% drop below average
            List<AnomalyAlert> alerts = detector.detect(
                    metric(MetricType.HRV, current), OptionalDouble.of(average));

            assertThat(alerts).hasSize(1);
            AnomalyAlert alert = alerts.get(0);
            assertThat(alert.getSeverity()).isEqualTo(Severity.MEDIUM);
            assertThat(alert.getMessage()).containsIgnoringCase("HRV");
            assertThat(alert.getMessage()).containsIgnoringCase("average");
        }

        @Test
        void shouldNotDetectAnomalyWhenHrvDropIsExactly30Percent() {
            double average = 50.0;
            double current = 35.0; // exactly 30% drop
            List<AnomalyAlert> alerts = detector.detect(
                    metric(MetricType.HRV, current), OptionalDouble.of(average));
            assertThat(alerts).isEmpty();
        }

        @Test
        void shouldNotDetectAnomalyWhenNoAverageAvailable() {
            List<AnomalyAlert> alerts = detector.detect(
                    metric(MetricType.HRV, 30.0), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }

        @Test
        void shouldNotDetectAnomalyWhenHrvIsAboveAverage() {
            List<AnomalyAlert> alerts = detector.detect(
                    metric(MetricType.HRV, 70.0), OptionalDouble.of(50.0));
            assertThat(alerts).isEmpty();
        }

        @Test
        void shouldNotDetectAnomalyWhenAverageIsZero() {
            List<AnomalyAlert> alerts = detector.detect(
                    metric(MetricType.HRV, 0.0), OptionalDouble.of(0.0));
            assertThat(alerts).isEmpty();
        }
    }

    @Nested
    @DisplayName("Non-alertable Metric Types")
    class NonAlertableTests {

        @Test
        void shouldReturnNoAlertsForSteps() {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.STEPS, 0.0), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }

        @Test
        void shouldReturnNoAlertsForCalories() {
            List<AnomalyAlert> alerts = detector.detect(metric(MetricType.CALORIES, 0.0), OptionalDouble.empty());
            assertThat(alerts).isEmpty();
        }
    }
}

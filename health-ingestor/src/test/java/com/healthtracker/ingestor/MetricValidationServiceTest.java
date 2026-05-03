package com.healthtracker.ingestor;

import com.healthtracker.ingestor.domain.exception.InvalidMetricException;
import com.healthtracker.ingestor.domain.model.IngestMetricCommand;
import com.healthtracker.ingestor.domain.model.MetricType;
import com.healthtracker.ingestor.domain.service.MetricValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("MetricValidationService")
class MetricValidationServiceTest {

    private MetricValidationService service;

    @BeforeEach
    void setUp() {
        service = new MetricValidationService();
    }

    private IngestMetricCommand command(MetricType type, double value) {
        return new IngestMetricCommand("user-1", type, value, "unit", Instant.now(), "Apple Watch");
    }

    @Nested
    @DisplayName("userId validation")
    class UserIdValidation {

        @Test
        void shouldThrowWhenUserIdIsBlank() {
            IngestMetricCommand cmd = new IngestMetricCommand(
                    "  ", MetricType.HEART_RATE, 75.0, "bpm", Instant.now(), "Watch");
            assertThatThrownBy(() -> service.validate(cmd))
                    .isInstanceOf(InvalidMetricException.class)
                    .hasMessageContaining("userId");
        }

        @Test
        void shouldThrowWhenUserIdIsNull() {
            IngestMetricCommand cmd = new IngestMetricCommand(
                    null, MetricType.HEART_RATE, 75.0, "bpm", Instant.now(), "Watch");
            assertThatThrownBy(() -> service.validate(cmd))
                    .isInstanceOf(InvalidMetricException.class)
                    .hasMessageContaining("userId");
        }
    }

    @Nested
    @DisplayName("HEART_RATE validation")
    class HeartRateValidation {

        @ParameterizedTest
        @ValueSource(doubles = {1.0, 75.0, 150.0, 299.0})
        void shouldPassForValidHeartRate(double value) {
            assertThatCode(() -> service.validate(command(MetricType.HEART_RATE, value)))
                    .doesNotThrowAnyException();
        }

        @ParameterizedTest
        @ValueSource(doubles = {0.0, -1.0, 300.0, 400.0})
        void shouldThrowForInvalidHeartRate(double value) {
            assertThatThrownBy(() -> service.validate(command(MetricType.HEART_RATE, value)))
                    .isInstanceOf(InvalidMetricException.class)
                    .hasMessageContaining("HEART_RATE");
        }
    }

    @Nested
    @DisplayName("STEPS validation")
    class StepsValidation {

        @ParameterizedTest
        @ValueSource(doubles = {0.0, 1.0, 10000.0})
        void shouldPassForValidSteps(double value) {
            assertThatCode(() -> service.validate(command(MetricType.STEPS, value)))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldThrowForNegativeSteps() {
            assertThatThrownBy(() -> service.validate(command(MetricType.STEPS, -1.0)))
                    .isInstanceOf(InvalidMetricException.class)
                    .hasMessageContaining("STEPS");
        }
    }

    @Nested
    @DisplayName("CALORIES validation")
    class CaloriesValidation {

        @ParameterizedTest
        @ValueSource(doubles = {0.0, 100.0, 5000.0})
        void shouldPassForValidCalories(double value) {
            assertThatCode(() -> service.validate(command(MetricType.CALORIES, value)))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldThrowForNegativeCalories() {
            assertThatThrownBy(() -> service.validate(command(MetricType.CALORIES, -0.1)))
                    .isInstanceOf(InvalidMetricException.class)
                    .hasMessageContaining("CALORIES");
        }
    }

    @Nested
    @DisplayName("SPO2 validation")
    class Spo2Validation {

        @ParameterizedTest
        @ValueSource(doubles = {0.0, 92.0, 99.0, 100.0})
        void shouldPassForValidSpo2(double value) {
            assertThatCode(() -> service.validate(command(MetricType.SPO2, value)))
                    .doesNotThrowAnyException();
        }

        @ParameterizedTest
        @ValueSource(doubles = {-1.0, 101.0})
        void shouldThrowForOutOfRangeSpo2(double value) {
            assertThatThrownBy(() -> service.validate(command(MetricType.SPO2, value)))
                    .isInstanceOf(InvalidMetricException.class)
                    .hasMessageContaining("SPO2");
        }
    }

    @Nested
    @DisplayName("HRV validation")
    class HrvValidation {

        @ParameterizedTest
        @ValueSource(doubles = {0.0, 50.0, 200.0})
        void shouldPassForValidHrv(double value) {
            assertThatCode(() -> service.validate(command(MetricType.HRV, value)))
                    .doesNotThrowAnyException();
        }

        @Test
        void shouldThrowForNegativeHrv() {
            assertThatThrownBy(() -> service.validate(command(MetricType.HRV, -0.001)))
                    .isInstanceOf(InvalidMetricException.class)
                    .hasMessageContaining("HRV");
        }
    }
}

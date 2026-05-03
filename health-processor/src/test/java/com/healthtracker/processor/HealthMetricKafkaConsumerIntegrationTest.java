package com.healthtracker.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthtracker.contracts.HealthMetricMessage;
import com.healthtracker.contracts.MetricType;
import com.healthtracker.processor.infrastructure.adapter.output.persistence.AnomalyAlertJpaRepository;
import com.healthtracker.processor.infrastructure.adapter.output.persistence.HealthMetricJpaRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("dev")
@EmbeddedKafka(
    partitions = 1,
    topics = {"health.metrics.raw", "health.metrics.raw.DLT"},
    brokerProperties = {"listeners=PLAINTEXT://localhost:29092", "port=29092"})
@DisplayName("HealthMetricKafkaConsumer Integration Test")
class HealthMetricKafkaConsumerIntegrationTest {

  @Container
  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>("postgres:16-alpine")
          .withDatabaseName("healthtracker")
          .withUsername("health")
          .withPassword("health123");

  @DynamicPropertySource
  static void configureProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("spring.kafka.bootstrap-servers", () -> "localhost:29092");
    registry.add(
        "spring.kafka.consumer.properties.spring.json.trusted.packages", () -> "*");
  }

  @Autowired private KafkaTemplate<String, HealthMetricMessage> kafkaTemplate;
  @Autowired private HealthMetricJpaRepository metricRepository;
  @Autowired private AnomalyAlertJpaRepository alertRepository;
  @Autowired private ObjectMapper objectMapper;

  @BeforeEach
  void setUp() {
    alertRepository.deleteAll();
    metricRepository.deleteAll();
  }

  @Test
  @DisplayName("should persist metric to database when valid Kafka message received")
  void shouldPersistMetricWhenMessageReceived() {
    HealthMetricMessage message =
        new HealthMetricMessage(
            UUID.randomUUID(),
            "user-test-1",
            MetricType.STEPS,
            8000.0,
            "steps",
            Instant.now().minusSeconds(60),
            "iPhone");

    kafkaTemplate.send("health.metrics.raw", message.userId(), message);

    await()
        .atMost(Duration.ofSeconds(30))
        .untilAsserted(() -> assertThat(metricRepository.count()).isEqualTo(1));

    var metrics = metricRepository.findAll();
    assertThat(metrics).hasSize(1);
    assertThat(metrics.get(0).getUserId()).isEqualTo("user-test-1");
    assertThat(metrics.get(0).getMetricType()).isEqualTo("STEPS");
    assertThat(metrics.get(0).getValue()).isEqualTo(8000.0);
  }

  @Test
  @DisplayName("should create anomaly alert when high heart rate metric received")
  void shouldCreateAlertForHighHeartRate() {
    HealthMetricMessage message =
        new HealthMetricMessage(
            UUID.randomUUID(),
            "user-test-2",
            MetricType.HEART_RATE,
            195.0,
            "bpm",
            Instant.now().minusSeconds(60),
            "Apple Watch");

    kafkaTemplate.send("health.metrics.raw", message.userId(), message);

    await()
        .atMost(Duration.ofSeconds(30))
        .untilAsserted(
            () -> {
              assertThat(metricRepository.count()).isEqualTo(1);
              assertThat(alertRepository.count()).isEqualTo(1);
            });

    var alerts = alertRepository.findAll();
    assertThat(alerts).hasSize(1);
    assertThat(alerts.get(0).getUserId()).isEqualTo("user-test-2");
    assertThat(alerts.get(0).getSeverity()).isEqualTo("HIGH");
    assertThat(alerts.get(0).getMessage()).contains("elevated");
    assertThat(alerts.get(0).isAcknowledged()).isFalse();
  }

  @Test
  @DisplayName("should deduplicate: same externalId twice → only one row persisted")
  void shouldDeduplicateDuplicateMessages() {
    UUID externalId = UUID.randomUUID();
    HealthMetricMessage message =
        new HealthMetricMessage(
            externalId,
            "user-test-dedup",
            MetricType.STEPS,
            5000.0,
            "steps",
            Instant.now().minusSeconds(60),
            "iPhone");

    kafkaTemplate.send("health.metrics.raw", message.userId(), message);
    kafkaTemplate.send("health.metrics.raw", message.userId(), message);

    await()
        .atMost(Duration.ofSeconds(30))
        .untilAsserted(() -> assertThat(metricRepository.count()).isGreaterThanOrEqualTo(1));

    // Give the second message time to be processed
    await()
        .pollDelay(Duration.ofSeconds(2))
        .atMost(Duration.ofSeconds(10))
        .untilAsserted(() -> assertThat(metricRepository.count()).isEqualTo(1));
  }

  @Test
  @DisplayName("should create anomaly alert for low SpO2")
  void shouldCreateAlertForLowSpo2() {
    HealthMetricMessage message =
        new HealthMetricMessage(
            UUID.randomUUID(),
            "user-test-3",
            MetricType.SPO2,
            88.0,
            "%",
            Instant.now().minusSeconds(60),
            "Apple Watch");

    kafkaTemplate.send("health.metrics.raw", message.userId(), message);

    await()
        .atMost(Duration.ofSeconds(30))
        .untilAsserted(() -> assertThat(alertRepository.count()).isEqualTo(1));

    var alerts = alertRepository.findAll();
    assertThat(alerts.get(0).getSeverity()).isEqualTo("MEDIUM");
    assertThat(alerts.get(0).getMessage()).containsIgnoringCase("oxygen");
  }
}

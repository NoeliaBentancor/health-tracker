package com.healthtracker.ingestor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthtracker.ingestor.infrastructure.adapter.output.messaging.HealthMetricMessage;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@EmbeddedKafka(
        partitions = 1,
        topics = {"health.metrics.raw"},
        brokerProperties = {"listeners=PLAINTEXT://localhost:19092", "port=19092"}
)
@DisplayName("MetricController Integration Test")
class MetricControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    private Consumer<String, HealthMetricMessage> consumer;

    @BeforeEach
    void setUpConsumer() {
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
                "test-group", "true", embeddedKafkaBroker);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        consumerProps.put(JsonDeserializer.TRUSTED_PACKAGES, "*");
        consumerProps.put(JsonDeserializer.VALUE_DEFAULT_TYPE, HealthMetricMessage.class.getName());

        DefaultKafkaConsumerFactory<String, HealthMetricMessage> factory =
                new DefaultKafkaConsumerFactory<>(consumerProps);
        consumer = factory.createConsumer();
        embeddedKafkaBroker.consumeFromAnEmbeddedTopic(consumer, "health.metrics.raw");
    }

    @AfterEach
    void tearDownConsumer() {
        consumer.close();
    }

    @Test
    @DisplayName("POST /api/v1/metrics should publish metrics to Kafka and return 202")
    void shouldPublishMetricsToKafka() throws Exception {
        String payload = """
                {
                  "userId": "user-123",
                  "data": [
                    {
                      "name": "Heart Rate",
                      "units": "bpm",
                      "data": [
                        { "date": "2024-01-15 10:30:00 +0000", "qty": 75.0, "source": "Apple Watch" },
                        { "date": "2024-01-15 11:00:00 +0000", "qty": 80.0, "source": "Apple Watch" }
                      ]
                    },
                    {
                      "name": "Steps",
                      "units": "steps",
                      "data": [
                        { "date": "2024-01-15 10:00:00 +0000", "qty": 1500.0, "source": "iPhone" }
                      ]
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.ingestedCount").value(3))
                .andExpect(jsonPath("$.skippedCount").value(0));

        ConsumerRecords<String, HealthMetricMessage> records =
                KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(10));

        assertThat(records.count()).isEqualTo(3);

        records.forEach(record -> {
            assertThat(record.key()).isEqualTo("user-123");
            assertThat(record.value()).isNotNull();
            assertThat(record.value().userId()).isEqualTo("user-123");
        });
    }

    @Test
    @DisplayName("POST with invalid userId should return 400")
    void shouldReturn400WhenUserIdMissing() throws Exception {
        String payload = """
                {
                  "userId": "",
                  "data": []
                }
                """;

        mockMvc.perform(post("/api/v1/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST with unknown metric name should skip and return 202 with skipped=0 and ingested=0")
    void shouldSkipUnknownMetricNames() throws Exception {
        String payload = """
                {
                  "userId": "user-456",
                  "data": [
                    {
                      "name": "Unknown Metric",
                      "units": "units",
                      "data": [
                        { "date": "2024-01-15 10:30:00 +0000", "qty": 50.0, "source": "Device" }
                      ]
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.ingestedCount").value(0));
    }
}

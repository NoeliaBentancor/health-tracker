package com.healthtracker.processor.infrastructure.config;

import com.healthtracker.processor.domain.port.output.IdGenerator;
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
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProcessorConfig {

  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  public AnomalyThresholds anomalyThresholds(
      @Value("${health.anomaly.heart-rate.high-threshold:180.0}") double hrHigh,
      @Value("${health.anomaly.heart-rate.low-threshold:40.0}") double hrLow,
      @Value("${health.anomaly.spo2.low-threshold:92.0}") double spo2Low,
      @Value("${health.anomaly.hrv.drop-percent-threshold:30.0}") double hrvDrop) {
    return new AnomalyThresholds(
        new HeartRateThresholds(hrHigh, hrLow),
        new Spo2Thresholds(spo2Low),
        new HrvThresholds(hrvDrop));
  }

  @Bean
  public AnomalyDetector anomalyDetector(
      AnomalyThresholds thresholds, Clock clock, IdGenerator ids) {
    return new AnomalyDetector(
        List.of(
            new HighHeartRateRule(thresholds, clock, ids),
            new LowHeartRateRule(thresholds, clock, ids),
            new LowSpO2Rule(thresholds, clock, ids),
            new HrvDropRule(thresholds, clock, ids)));
  }
}

package com.healthtracker.ingestor.infrastructure.config;

import com.healthtracker.ingestor.domain.service.MetricValidationService;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IngestorConfig {

  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  public MetricValidationService metricValidationService() {
    return new MetricValidationService();
  }
}

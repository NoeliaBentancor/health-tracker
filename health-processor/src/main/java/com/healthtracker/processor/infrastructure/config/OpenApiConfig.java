package com.healthtracker.processor.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI openAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Health Processor API")
                .description(
                    "Queries persisted health metrics and anomaly alerts. "
                        + "Real-time alerts are pushed over WebSocket at ws://host:8082/ws/metrics/{userId}.")
                .version("1.0.0")
                .contact(new Contact().name("Health Tracker").url("https://github.com/noeliabentancor"))
                .license(new License().name("MIT")));
  }
}

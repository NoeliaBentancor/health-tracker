package com.healthtracker.ingestor.infrastructure.config;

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
                .title("Health Ingestor API")
                .description(
                    "Accepts health metric batches from the Health Auto Export iOS app "
                        + "and publishes them to the Kafka `health.metrics.raw` topic.")
                .version("1.0.0")
                .contact(new Contact().name("Health Tracker").url("https://github.com/noeliabentancor"))
                .license(new License().name("MIT")));
  }
}

package com.healthtracker.processor.infrastructure.config;

import com.healthtracker.processor.infrastructure.adapter.input.websocket.HealthMetricWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

  private final HealthMetricWebSocketHandler healthMetricWebSocketHandler;

  @Value("${health.cors.allowed-origins:http://localhost:3000,http://localhost:8080}")
  private String[] allowedOrigins;

  @Override
  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    registry
        .addHandler(healthMetricWebSocketHandler, "/ws/metrics/{userId}")
        .setAllowedOrigins(allowedOrigins);
  }
}

package com.healthtracker.processor.infrastructure.adapter.input.websocket;

import com.healthtracker.contracts.AlertEvent;
import com.healthtracker.processor.domain.model.AnomalyAlert;
import com.healthtracker.processor.domain.port.output.AlertNotifierPort;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * WebSocket implementation of {@link AlertNotifierPort}.
 * Uses the typed {@link AlertEvent} contract from shared-contracts for serialization.
 */
@Component
@RequiredArgsConstructor
public class WebSocketAlertNotifier implements AlertNotifierPort {

  private static final Logger log = LoggerFactory.getLogger(WebSocketAlertNotifier.class);

  private final HealthMetricWebSocketHandler webSocketHandler;

  @Override
  public void notify(AnomalyAlert alert) {
    log.debug(
        "Notifying WebSocket: userId={}, alertId={}, severity={}",
        alert.getUserId(),
        alert.getId(),
        alert.getSeverity());

    AlertEvent event =
        new AlertEvent(
            alert.getId(),
            alert.getUserId(),
            alert.getMetricId(),
            alert.getSeverity().name(),
            alert.getMessage(),
            alert.getDetectedAt(),
            alert.isAcknowledged());

    webSocketHandler.sendToUser(alert.getUserId(), event);
  }
}

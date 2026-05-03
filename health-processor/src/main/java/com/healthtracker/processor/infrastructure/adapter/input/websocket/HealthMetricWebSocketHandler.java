package com.healthtracker.processor.infrastructure.adapter.input.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriTemplate;

/**
 * WebSocket handler maintaining per-user sessions and pushing alert payloads in real time.
 *
 * <p>Clients connect at {@code ws://host:8082/ws/metrics/{userId}}.
 */
@Component
@RequiredArgsConstructor
public class HealthMetricWebSocketHandler extends TextWebSocketHandler {

  private static final Logger log = LoggerFactory.getLogger(HealthMetricWebSocketHandler.class);
  private static final UriTemplate PATH_TEMPLATE = new UriTemplate("/ws/metrics/{userId}");

  private final ObjectMapper objectMapper;
  private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    String userId = extractUserId(session);
    if (userId != null) {
      sessions.put(userId, session);
      log.info("WebSocket connected: userId={}, sessionId={}", userId, session.getId());
    } else {
      log.warn("WebSocket connection rejected — missing userId, sessionId={}", session.getId());
      try {
        session.close(CloseStatus.BAD_DATA.withReason("userId missing in path"));
      } catch (IOException ignored) {
      }
    }
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    String userId = extractUserId(session);
    if (userId != null) {
      sessions.remove(userId);
      log.info(
          "WebSocket closed: userId={}, sessionId={}, status={}", userId, session.getId(), status);
    }
  }

  @Override
  public void handleTransportError(WebSocketSession session, Throwable exception) {
    String userId = extractUserId(session);
    log.error(
        "WebSocket error: userId={}, sessionId={}, error={}",
        userId,
        session.getId(),
        exception.getMessage(),
        exception);
    sessions.remove(userId);
  }

  public void sendToUser(String userId, Object payload) {
    WebSocketSession session = sessions.get(userId);
    if (session == null || !session.isOpen()) {
      log.debug("No active WebSocket session for userId={}", userId);
      return;
    }
    try {
      session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
    } catch (IOException e) {
      log.error("Failed to send WebSocket message: userId={}, error={}", userId, e.getMessage(), e);
    }
  }

  private String extractUserId(WebSocketSession session) {
    URI uri = session.getUri();
    if (uri == null) {
      return null;
    }
    Map<String, String> vars = PATH_TEMPLATE.match(uri.getPath());
    return vars.get("userId");
  }
}

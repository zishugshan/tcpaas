package com.tcpaas.voice.controller;

import com.tcpaas.voice.service.VoiceWebSocketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class VoiceWebSocketController extends TextWebSocketHandler {

    private final VoiceWebSocketService webSocketService;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        log.info("WebSocket connection established: sessionId={}, remote={}",
                session.getId(), session.getRemoteAddress());
        webSocketService.registerSession(session);

        try {
            String welcome = String.format(
                    "{\"type\":\"CONNECTED\",\"sessionId\":\"%s\",\"message\":\"Connected to Voice Service\"}",
                    session.getId());
            session.sendMessage(new TextMessage(welcome));
        } catch (IOException e) {
            log.error("Failed to send welcome message to session {}", session.getId(), e);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String payload = message.getPayload();
        log.debug("WebSocket message received from {}: {}", session.getId(), payload);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = new com.fasterxml.jackson.databind.ObjectMapper()
                    .readValue(payload, Map.class);
            String type = (String) data.getOrDefault("type", "");

            switch (type) {
                case "PING" -> {
                    session.sendMessage(new TextMessage(
                            "{\"type\":\"PONG\",\"timestamp\":\"" + java.time.Instant.now() + "\"}"));
                }
                case "SUBSCRIBE_CALL" -> {
                    String callId = (String) data.get("callId");
                    session.getAttributes().put("subscribed_call", callId);
                    log.info("Session {} subscribed to call events for {}", session.getId(), callId);
                }
                case "UNSUBSCRIBE_CALL" -> {
                    session.getAttributes().remove("subscribed_call");
                    log.info("Session {} unsubscribed from call events", session.getId());
                }
                default -> log.warn("Unknown WebSocket message type: {}", type);
            }
        } catch (Exception e) {
            log.error("Error processing WebSocket message from {}: {}", session.getId(), e.getMessage());
            try {
                session.sendMessage(new TextMessage(
                        "{\"type\":\"ERROR\",\"message\":\"Invalid message format\"}"));
            } catch (IOException ex) {
                log.error("Failed to send error message", ex);
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("WebSocket connection closed: sessionId={}, status={}",
                session.getId(), status);
        webSocketService.unregisterSession(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.error("WebSocket transport error for session {}: {}",
                session.getId(), exception.getMessage());
        webSocketService.unregisterSession(session);
    }
}

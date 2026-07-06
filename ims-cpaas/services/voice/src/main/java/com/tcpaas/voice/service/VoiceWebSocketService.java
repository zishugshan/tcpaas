package com.tcpaas.voice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceWebSocketService {

    private final Set<org.springframework.web.socket.WebSocketSession> sessions = new CopyOnWriteArraySet<>();
    private final ObjectMapper objectMapper;

    public void registerSession(org.springframework.web.socket.WebSocketSession session) {
        sessions.add(session);
        log.debug("WebSocket session registered: {}, total sessions: {}",
                session.getId(), sessions.size());
    }

    public void unregisterSession(org.springframework.web.socket.WebSocketSession session) {
        sessions.remove(session);
        log.debug("WebSocket session unregistered: {}, total sessions: {}",
                session.getId(), sessions.size());
    }

    @Async("voiceTaskExecutor")
    public void broadcastCallEvent(String callId, String newStatus, String oldStatus, Map<String, Object> metadata) {
        Map<String, Object> event = Map.of(
                "type", "CALL_EVENT",
                "callId", callId,
                "oldStatus", oldStatus,
                "newStatus", newStatus,
                "metadata", metadata != null ? metadata : Map.of(),
                "timestamp", Instant.now().toString()
        );

        broadcast(event);
    }

    @Async("voiceTaskExecutor")
    public void broadcastRecordingEvent(String callId, String recordingId, String status) {
        Map<String, Object> event = Map.of(
                "type", "RECORDING_EVENT",
                "callId", callId,
                "recordingId", recordingId,
                "status", status,
                "timestamp", Instant.now().toString()
        );

        broadcast(event);
    }

    @Async("voiceTaskExecutor")
    public void broadcastDtmfEvent(String callId, String digits) {
        Map<String, Object> event = Map.of(
                "type", "DTMF_EVENT",
                "callId", callId,
                "digits", digits,
                "timestamp", Instant.now().toString()
        );

        broadcast(event);
    }

    private void broadcast(Map<String, Object> event) {
        String message;
        try {
            message = objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            log.error("Failed to serialize WebSocket event", e);
            return;
        }

        for (org.springframework.web.socket.WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    synchronized (session) {
                        session.sendMessage(
                                new org.springframework.web.socket.TextMessage(message));
                    }
                } catch (IOException e) {
                    log.warn("Failed to send WebSocket message to session {}: {}",
                            session.getId(), e.getMessage());
                    sessions.remove(session);
                }
            } else {
                sessions.remove(session);
            }
        }
    }
}

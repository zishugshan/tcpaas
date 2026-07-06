package com.tcpaas.voice.config;

import com.tcpaas.voice.controller.VoiceWebSocketController;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final VoiceWebSocketController voiceWebSocketController;

    public WebSocketConfig(VoiceWebSocketController voiceWebSocketController) {
        this.voiceWebSocketController = voiceWebSocketController;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(voiceWebSocketController, "/ws/voice/events")
                .setAllowedOrigins("*")
                .withSockJS();
    }
}

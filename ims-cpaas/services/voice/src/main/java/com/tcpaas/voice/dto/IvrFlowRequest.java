package com.tcpaas.voice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IvrFlowRequest {
    @NotBlank(message = "name is required")
    private String name;

    private String description;

    private String greetingMessage;

    private String greetingAudioUrl;

    private String fallbackMessage;

    private Map<String, MenuOption> menuOptions;

    private Integer timeoutSeconds;

    private Integer maxAttempts;

    private Boolean enabled;

    private Boolean defaultFlow;

    private String flowDefinition;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MenuOption {
        private String key;
        private String action;
        private String target;
        private String message;
        private String audioUrl;
        private Map<String, String> params;
    }
}

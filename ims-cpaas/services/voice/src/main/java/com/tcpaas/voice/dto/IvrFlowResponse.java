package com.tcpaas.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IvrFlowResponse {
    private String flowId;
    private String name;
    private String description;
    private String greetingMessage;
    private Boolean enabled;
    private Boolean defaultFlow;
    private Integer timeoutSeconds;
    private Integer maxAttempts;
    private Instant createdAt;
    private Instant updatedAt;
}

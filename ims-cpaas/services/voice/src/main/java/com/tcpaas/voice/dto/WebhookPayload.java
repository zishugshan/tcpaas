package com.tcpaas.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebhookPayload {
    private String type;
    private String callId;
    private Object data;
    private String timestamp;
    private Map<String, Object> metadata;
}

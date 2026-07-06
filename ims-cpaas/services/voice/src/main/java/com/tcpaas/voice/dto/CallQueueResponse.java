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
public class CallQueueResponse {
    private String queueId;
    private String name;
    private String description;
    private String strategy;
    private Integer maxWaitTimeSeconds;
    private Integer maxQueueSize;
    private String musicOnHoldUrl;
    private Boolean enabled;
    private Instant createdAt;
    private Instant updatedAt;
}

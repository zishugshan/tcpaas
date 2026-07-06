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
public class RingGroupResponse {
    private String ringGroupId;
    private String name;
    private String description;
    private String strategy;
    private Integer ringTimeoutSeconds;
    private String extension;
    private Boolean enabled;
    private Instant createdAt;
    private Instant updatedAt;
}

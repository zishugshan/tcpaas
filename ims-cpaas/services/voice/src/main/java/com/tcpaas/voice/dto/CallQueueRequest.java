package com.tcpaas.voice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CallQueueRequest {
    @NotBlank(message = "name is required")
    private String name;

    private String description;

    private String strategy;

    private Integer maxWaitTimeSeconds;

    private Integer maxQueueSize;

    private String musicOnHoldUrl;

    private List<String> agentIds;

    private List<String> skills;

    private Boolean enabled;

    private String wrapUpTime;
}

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
public class RingGroupRequest {
    @NotBlank(message = "name is required")
    private String name;

    private String description;

    @NotBlank(message = "strategy is required")
    private String strategy;

    private Integer ringTimeoutSeconds;

    private List<Member> members;

    private String extension;

    private Boolean enabled;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Member {
        private String type;
        private String value;
        private Integer priority;
        private Integer timeoutSeconds;
    }
}

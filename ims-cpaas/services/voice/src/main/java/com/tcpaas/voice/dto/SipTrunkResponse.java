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
public class SipTrunkResponse {
    private String trunkId;
    private String name;
    private String description;
    private String host;
    private Integer port;
    private String transport;
    private String sipDomain;
    private String outboundProxy;
    private Boolean register;
    private Boolean enabled;
    private Integer maxConcurrentCalls;
    private Instant createdAt;
    private Instant updatedAt;
}

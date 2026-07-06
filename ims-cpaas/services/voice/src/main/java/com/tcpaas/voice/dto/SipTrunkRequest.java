package com.tcpaas.voice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SipTrunkRequest {
    @NotBlank(message = "name is required")
    private String name;

    private String description;

    @NotBlank(message = "host is required")
    private String host;

    @Min(1) @Max(65535)
    private Integer port;

    private String transport;

    private String username;

    private String password;

    private String sipDomain;

    private String outboundProxy;

    private Boolean register;

    private Integer registrationExpirySeconds;

    private List<String> codecs;

    private Boolean enabled;

    private List<String> acl;

    private Map<String, String> customSipHeaders;

    private Integer maxConcurrentCalls;

    private Map<String, String> dnisRouting;
}

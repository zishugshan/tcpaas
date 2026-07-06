package com.imscpaas.sms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateResponse {

    private UUID id;
    private String name;
    private String body;
    private String description;
    private String category;
    private Integer variablesCount;
    private Boolean isActive;
    private String dlrUrl;
    private String fromNumberOverride;
    private Instant createdAt;
    private Instant updatedAt;
}

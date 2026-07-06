package com.imscpaas.sms.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleSmsRequest {

    @NotBlank(message = "To number is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{6,14}$", message = "Invalid phone number format")
    private String to;

    @NotBlank(message = "From number is required")
    @Size(max = 20)
    private String from;

    @NotBlank(message = "Message body is required")
    @Size(max = 5000)
    private String body;

    @Future(message = "Schedule time must be in the future")
    private Instant scheduleAt;

    private UUID templateId;

    private Map<String, String> templateVariables;

    private String dlrUrl;

    private String webhookUrl;

    private String correlationId;

    private Map<String, Object> metadata;
}

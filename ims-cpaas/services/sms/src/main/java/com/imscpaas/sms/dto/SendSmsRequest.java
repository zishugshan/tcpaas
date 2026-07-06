package com.imscpaas.sms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendSmsRequest {

    @NotBlank(message = "To number is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{6,14}$", message = "Invalid phone number format (E.164 expected)")
    private String to;

    @NotBlank(message = "From number is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{6,14}$|^[A-Za-z0-9]{1,11}$", message = "Invalid sender ID or phone number")
    @Size(max = 20, message = "From number must not exceed 20 characters")
    private String from;

    @NotBlank(message = "Message body is required")
    @Size(max = 5000, message = "Message body must not exceed 5000 characters")
    private String body;

    private UUID templateId;

    private Map<String, String> templateVariables;

    private String dlrUrl;

    private String dlrMethod;

    private String webhookUrl;

    @Builder.Default
    private Integer priority = 0;

    private Integer ttlSeconds;

    private String correlationId;

    private Map<String, Object> metadata;

    @Size(max = 50)
    private String region;
}

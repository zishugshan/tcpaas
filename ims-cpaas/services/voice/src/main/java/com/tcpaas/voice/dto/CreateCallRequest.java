package com.tcpaas.voice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCallRequest {

    @NotBlank(message = "from is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{6,14}$", message = "Invalid phone number format")
    private String from;

    @NotBlank(message = "to is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{6,14}$", message = "Invalid phone number format")
    private String to;

    private String displayName;

    private Boolean recordCall;

    private String callWebhookUrl;

    private String statusCallbackUrl;

    private String sipTrunkId;

    private String ivrFlowId;

    private String queueId;

    private String ringGroupId;

    private String answerUrl;

    private String fallbackUrl;

    private Map<String, String> sipHeaders;

    private Map<String, String> customHeaders;

    @Builder.Default
    private Integer timeoutSeconds = 30;

    private Map<String, Object> metadata;
}

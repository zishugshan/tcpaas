package com.imscpaas.sms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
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
public class SendBulkSmsRequest {

    @NotBlank(message = "From number is required")
    @Size(max = 20, message = "From number must not exceed 20 characters")
    private String from;

    @NotBlank(message = "Message body is required")
    @Size(max = 5000, message = "Message body must not exceed 5000 characters")
    private String body;

    @NotEmpty(message = "At least one recipient is required")
    @Valid
    private List<BulkRecipient> recipients;

    private String dlrUrl;

    private String dlrMethod;

    @Builder.Default
    private Integer maxMessagesPerSecond = 10;

    private Map<String, Object> metadata;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BulkRecipient {

        @NotBlank(message = "Phone number is required")
        @Size(max = 20)
        private String to;

        private String name;

        private Map<String, String> templateVariables;
    }
}

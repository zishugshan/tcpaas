package com.imscpaas.sms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCampaignRequest {

    @NotBlank(message = "Campaign name is required")
    @Size(max = 200)
    private String name;

    @Size(max = 1000)
    private String description;

    private UUID templateId;

    @NotBlank(message = "From number is required")
    @Size(max = 20)
    private String fromNumber;

    @NotEmpty(message = "At least one recipient is required")
    private List<CampaignRecipient> recipients;

    private Instant scheduledStart;

    private Instant scheduledEnd;

    @Builder.Default
    private Integer maxMessagesPerSecond = 10;

    private Map<String, Object> metadata;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CampaignRecipient {

        @NotBlank(message = "Phone number is required")
        @Size(max = 20)
        private String phoneNumber;

        @Size(max = 100)
        private String name;

        private Map<String, String> templateVariables;
    }
}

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
public class CampaignResponse {

    private UUID id;
    private String name;
    private String description;
    private String status;
    private UUID templateId;
    private String fromNumber;
    private Instant scheduledStart;
    private Instant scheduledEnd;
    private Integer totalRecipients;
    private Integer sentCount;
    private Integer deliveredCount;
    private Integer failedCount;
    private Integer maxMessagesPerSecond;
    private Instant createdAt;
    private Instant updatedAt;
}

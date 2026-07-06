package com.tcpaas.voice.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateConferenceRequest {
    @NotBlank(message = "name is required")
    private String name;

    private Boolean muteOnEntry;

    private Boolean recordConference;

    private Boolean enableDtmf;

    private String pinCode;

    private Integer maxParticipants;

    private String beepSound;

    private String welcomeMessage;

    private String conferenceWebhookUrl;

    private String statusCallbackUrl;
}

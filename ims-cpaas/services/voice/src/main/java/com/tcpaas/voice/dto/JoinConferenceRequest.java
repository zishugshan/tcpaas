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
public class JoinConferenceRequest {
    @NotBlank(message = "callId is required")
    private String callId;

    private String pinCode;

    private Boolean mute;

    private Boolean deaf;
}

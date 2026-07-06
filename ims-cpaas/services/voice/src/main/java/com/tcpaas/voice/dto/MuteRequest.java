package com.tcpaas.voice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MuteRequest {
    @NotBlank(message = "callId is required")
    private String callId;

    @NotNull(message = "mute flag is required")
    private Boolean mute;
}

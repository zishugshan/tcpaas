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
public class HoldRequest {
    @NotBlank(message = "callId is required")
    private String callId;

    @NotNull(message = "hold flag is required")
    private Boolean hold;
}

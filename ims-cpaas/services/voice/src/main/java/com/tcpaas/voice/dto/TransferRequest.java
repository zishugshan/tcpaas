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
public class TransferRequest {
    @NotBlank(message = "callId is required")
    private String callId;

    @NotBlank(message = "target is required")
    @Pattern(regexp = "^\\+?[1-9]\\d{6,14}$", message = "Invalid target phone number")
    private String target;

    private String transferType;

    private Map<String, String> sipHeaders;
}

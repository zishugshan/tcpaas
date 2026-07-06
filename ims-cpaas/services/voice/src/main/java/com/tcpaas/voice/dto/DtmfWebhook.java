package com.tcpaas.voice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DtmfWebhook {
    private String callId;
    private String digits;
    private Integer durationMs;
    private Instant timestamp;
    private String accountSid;
}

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
public class IncomingMessageResponse {

    private UUID messageId;
    private String from;
    private String to;
    private String body;
    private Instant receivedAt;
}

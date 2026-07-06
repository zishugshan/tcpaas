package com.imscpaas.sms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendBulkSmsResponse {

    private UUID batchId;
    private int totalRecipients;
    private int acceptedCount;
    private int rejectedCount;
    private List<BulkMessageResult> results;
}

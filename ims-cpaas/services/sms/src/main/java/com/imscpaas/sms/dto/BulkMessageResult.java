package com.imscpaas.sms.dto;

import com.imscpaas.sms.model.MessageStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkMessageResult {

    private String to;
    private UUID messageId;
    private MessageStatus status;
    private String error;
    private String errorCode;
}

package com.imscpaas.sms.model;

public enum MessageStatus {
    QUEUED,
    PENDING,
    SENT,
    DELIVERED,
    FAILED,
    REJECTED,
    SCHEDULED,
    EXPIRED,
    UNKNOWN
}

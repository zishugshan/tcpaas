package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SipTransaction {
    private String transactionId;
    private String branchId;
    private String callId;
    private String cseq;
    private String method;
    private TransactionType type;
    private volatile TransactionState state;
    private long createdTimestamp;
    private long timeoutTimestamp;
    private int retryCount;
    private int maxRetries;
    private transient CompletableFuture<SipMessage> future;
    private SipMessage request;
    private SipMessage response;

    public enum TransactionType {
        CLIENT,
        SERVER
    }

    public enum TransactionState {
        TRYING,
        PROCEEDING,
        COMPLETED,
        CONFIRMED,
        TERMINATED
    }

    public static SipTransaction createClient(String method, long timeoutMs) {
        SipTransaction tx = SipTransaction.builder()
                .transactionId(UUID.randomUUID().toString())
                .branchId("z9hG4bK" + UUID.randomUUID().toString().replace("-", ""))
                .method(method)
                .type(TransactionType.CLIENT)
                .state(TransactionState.TRYING)
                .createdTimestamp(System.currentTimeMillis())
                .timeoutTimestamp(System.currentTimeMillis() + timeoutMs)
                .retryCount(0)
                .maxRetries(3)
                .future(new CompletableFuture<>())
                .build();
        return tx;
    }

    public boolean isTimedOut() {
        return System.currentTimeMillis() > timeoutTimestamp;
    }

    public long remainingTimeMs() {
        return Math.max(0, timeoutTimestamp - System.currentTimeMillis());
    }
}

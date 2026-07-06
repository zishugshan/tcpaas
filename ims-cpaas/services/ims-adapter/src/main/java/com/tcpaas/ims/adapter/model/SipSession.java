package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.sip.Dialog;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SipSession {
    private String sessionId;
    private String callId;
    private String fromUri;
    private String fromTag;
    private String toUri;
    private String toTag;
    private String contact;
    private String userAgent;
    private String sdpOffer;
    private String sdpAnswer;
    private volatile SessionState state;
    private Dialog dialog;
    private String serverTransactionId;
    private String clientTransactionId;
    @Builder.Default
    private List<String> routeSet = new CopyOnWriteArrayList<>();
    @Builder.Default
    private List<String> recordRoute = new CopyOnWriteArrayList<>();
    private long createdTimestamp;
    private long lastActivityTimestamp;
    private String mediaSessionId;
    private String chargingCorrelationId;
    private String applicationServerState;

    public enum SessionState {
        INITIATING,
        PROCEEDING,
        EARLY_MEDIA,
        CONFIRMED,
        TERMINATING,
        TERMINATED
    }

    public static SipSession createNew(String fromUri, String toUri) {
        return SipSession.builder()
                .sessionId(UUID.randomUUID().toString())
                .callId(UUID.randomUUID().toString().replace("-", ""))
                .fromUri(fromUri)
                .toUri(toUri)
                .state(SessionState.INITIATING)
                .createdTimestamp(System.currentTimeMillis())
                .lastActivityTimestamp(System.currentTimeMillis())
                .build();
    }

    public void touch() {
        this.lastActivityTimestamp = System.currentTimeMillis();
    }

    public boolean isExpired(long timeoutMs) {
        return System.currentTimeMillis() - lastActivityTimestamp > timeoutMs;
    }
}

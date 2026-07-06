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
public class DiameterSession {
    private String sessionId;
    private String diameterSessionId;
    private String subscriberId;
    private String publicIdentity;
    private String privateIdentity;
    private SessionState state;
    private String originHost;
    private String originRealm;
    private String destinationHost;
    private String destinationRealm;
    private long authApplicationId;
    private long createdTimestamp;
    private long lastActivityTimestamp;
    private long timeoutTimestamp;
    private transient CompletableFuture<DiameterMessage> responseFuture;
    private DiameterMessage lastRequest;
    private DiameterMessage lastResponse;
    private int retryCount;
    private String serverName;
    private String visitedNetworkId;
    private long resultCode;

    public enum SessionState {
        IDLE,
        AUTHENTICATING,
        AUTHENTICATED,
        LOCATION_UPDATING,
        LOCATION_UPDATED,
        REGISTERING,
        REGISTERED,
        DEREGISTERING,
        DEREGISTERED,
        TERMINATED,
        FAILED
    }

    public static DiameterSession create(String publicIdentity, String privateIdentity) {
        return DiameterSession.builder()
                .sessionId(UUID.randomUUID().toString())
                .diameterSessionId(UUID.randomUUID().toString())
                .publicIdentity(publicIdentity)
                .privateIdentity(privateIdentity)
                .state(SessionState.IDLE)
                .createdTimestamp(System.currentTimeMillis())
                .lastActivityTimestamp(System.currentTimeMillis())
                .timeoutTimestamp(System.currentTimeMillis() + 30000)
                .responseFuture(new CompletableFuture<>())
                .build();
    }

    public void touch() {
        this.lastActivityTimestamp = System.currentTimeMillis();
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > timeoutTimestamp;
    }
}

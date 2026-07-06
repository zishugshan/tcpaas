package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImsRegistration {
    private String registrationId;
    private String publicIdentity;
    private String privateIdentity;
    private String contact;
    private String realm;
    private RegistrationState state;
    private String scscfName;
    private String scscfUri;
    private String visitedNetworkId;
    private String pAccessNetworkInfo;
    private String authorizationScheme;
    private String authenticationVectors;
    private String serviceProfile;
    private String initialFilterCriteria;
    private int expires;
    private int cseq;
    private long createdTimestamp;
    private long lastModifiedTimestamp;
    private long expiryTimestamp;
    @Builder.Default
    private java.util.List<String> serviceRoutes = new CopyOnWriteArrayList<>();
    @Builder.Default
    private java.util.List<String> pathHeaders = new CopyOnWriteArrayList<>();
    private boolean wildcarded;
    private boolean barred;
    private String diameterSessionId;
    private String chargingCorrelationId;

    public enum RegistrationState {
        NOT_REGISTERED,
        REGISTERING,
        REGISTERED,
        RE_REGISTERING,
        DEREGISTERING,
        DEREGISTERED,
        AUTH_PENDING,
        AUTH_FAILED,
        EXPIRED
    }

    public static ImsRegistration create(String publicIdentity, String privateIdentity) {
        return ImsRegistration.builder()
                .registrationId(UUID.randomUUID().toString())
                .publicIdentity(publicIdentity)
                .privateIdentity(privateIdentity)
                .state(RegistrationState.NOT_REGISTERED)
                .registrationId(java.util.UUID.randomUUID().toString())
                .createdTimestamp(System.currentTimeMillis())
                .lastModifiedTimestamp(System.currentTimeMillis())
                .expiryTimestamp(System.currentTimeMillis())
                .serviceRoutes(new CopyOnWriteArrayList<>())
                .pathHeaders(new CopyOnWriteArrayList<>())
                .build();
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiryTimestamp;
    }

    public boolean isRegistered() {
        return state == RegistrationState.REGISTERED;
    }

    public void touch() {
        this.lastModifiedTimestamp = System.currentTimeMillis();
    }

    public long remainingLifetime() {
        return Math.max(0, expiryTimestamp - System.currentTimeMillis());
    }
}

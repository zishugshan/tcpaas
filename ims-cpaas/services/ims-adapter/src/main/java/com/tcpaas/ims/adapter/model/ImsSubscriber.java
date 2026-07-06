package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImsSubscriber {
    private String subscriberId;
    private String publicIdentity;
    private String privateIdentity;
    private String displayName;
    private String realm;
    private SubscriberState state;
    private String scscfName;
    private String serviceProfileId;
    private String wildcardedIdentity;
    private boolean barred;
    private boolean registered;
    private long createdTimestamp;

    @Builder.Default
    private List<ServiceProfile> serviceProfiles = new CopyOnWriteArrayList<>();

    @Builder.Default
    private List<InitialFilterCriteria> ifcs = new CopyOnWriteArrayList<>();

    @Builder.Default
    private List<String> associatedIdentities = new CopyOnWriteArrayList<>();

    private String msisdn;
    private String imsi;
    private String networkId;
    private String chargingInfo;

    public enum SubscriberState {
        ACTIVE,
        SUSPENDED,
        BARRED,
        DEREGISTERED,
        UNKNOWN
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ServiceProfile {
        private String profileId;
        private String profileName;
        private List<String> publicIdentities;
        private List<String> coreNetworkServiceAuthorizations;
        private List<InitialFilterCriteria> ifcs;
        private String sharedIfcsSetId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InitialFilterCriteria {
        private int priority;
        private String triggerPoint;
        private String applicationServerName;
        private ApplicationServerType asType;
        private boolean defaultHandling;
        private String serviceInfo;
        private List<String> sdpMediaComponents;
        private List<String> methodList;
        private List<String> headerList;
        private List<String> sessionCaseList;
        private List<String> sessionDescriptionLineList;
        private boolean registrationLessIndication;

        public enum ApplicationServerType {
            SIP,
            HTTP,
            DIAMETER,
            SOAP
        }
    }

    public static ImsSubscriber create(String publicIdentity, String privateIdentity) {
        return ImsSubscriber.builder()
                .subscriberId(java.util.UUID.randomUUID().toString())
                .publicIdentity(publicIdentity)
                .privateIdentity(privateIdentity)
                .state(SubscriberState.ACTIVE)
                .registered(false)
                .createdTimestamp(System.currentTimeMillis())
                .serviceProfiles(new CopyOnWriteArrayList<>())
                .ifcs(new CopyOnWriteArrayList<>())
                .associatedIdentities(new CopyOnWriteArrayList<>())
                .build();
    }
}

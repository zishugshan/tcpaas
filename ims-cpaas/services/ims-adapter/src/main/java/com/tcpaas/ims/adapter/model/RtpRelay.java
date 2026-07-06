package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RtpRelay {
    private String relayId;
    private String sourceSdp;
    private String destinationSdp;
    private String localSdp;
    private int sourceRtpPort;
    private int sourceRtcpPort;
    private int destinationRtpPort;
    private int destinationRtcpPort;
    private int localRtpPort;
    private int localRtcpPort;
    private boolean srtpEnabled;
    private String srtpKey;
    private String relayType;
    private RelayState state;
    private long createdTimestamp;
    private long lastActivityTimestamp;
    private String mediaSessionIdA;
    private String mediaSessionIdB;

    public enum RelayState {
        CREATED,
        ACTIVE,
        BRIDGED,
        DESTROYED,
        FAILED
    }

    public static RtpRelay create(String sourceSdp, String destinationSdp, String relayType) {
        return RtpRelay.builder()
                .relayId(UUID.randomUUID().toString())
                .sourceSdp(sourceSdp)
                .destinationSdp(destinationSdp)
                .relayType(relayType)
                .state(RelayState.CREATED)
                .createdTimestamp(System.currentTimeMillis())
                .lastActivityTimestamp(System.currentTimeMillis())
                .build();
    }

    public void touch() {
        this.lastActivityTimestamp = System.currentTimeMillis();
    }
}

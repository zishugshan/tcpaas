package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MediaSession {
    private String mediaSessionId;
    private String sipSessionId;
    private MediaState state;
    private String sdpOffer;
    private String sdpAnswer;
    private int localRtpPort;
    private int localRtcpPort;
    private int remoteRtpPort;
    private int remoteRtcpPort;
    private String remoteHost;
    private String localHost;
    @Builder.Default
    private List<String> negotiatedCodecs = new ArrayList<>();
    @Builder.Default
    private List<String> offeredCodecs = new ArrayList<>();
    private String selectedCodec;
    private boolean srtpEnabled;
    private String srtpKey;
    private String srtpSuite;
    private String mediaType;
    private String direction;
    private long createdTimestamp;
    private long lastActivityTimestamp;
    private long timeoutTimestamp;
    private String bridgeGroupId;
    private String relayId;

    public enum MediaState {
        CREATED,
        NEGOTIATING,
        NEGOTIATED,
        ACTIVE,
        BRIDGED,
        PLAYING,
        PAUSED,
        DESTROYED,
        FAILED
    }

    public static MediaSession create(String sdpOffer) {
        return MediaSession.builder()
                .mediaSessionId(UUID.randomUUID().toString())
                .state(MediaState.CREATED)
                .sdpOffer(sdpOffer)
                .createdTimestamp(System.currentTimeMillis())
                .lastActivityTimestamp(System.currentTimeMillis())
                .negotiatedCodecs(new ArrayList<>())
                .offeredCodecs(new ArrayList<>())
                .build();
    }

    public void touch() {
        this.lastActivityTimestamp = System.currentTimeMillis();
    }

    public boolean isExpired(long timeoutMs) {
        return System.currentTimeMillis() - lastActivityTimestamp > timeoutMs;
    }
}

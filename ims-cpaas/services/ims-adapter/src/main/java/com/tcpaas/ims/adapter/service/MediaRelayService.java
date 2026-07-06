package com.tcpaas.ims.adapter.service;

import com.tcpaas.ims.adapter.model.MediaSession;
import com.tcpaas.ims.adapter.model.RtpRelay;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class MediaRelayService {

    @Value("${ims.media.rtp-port-range.start:10000}")
    private int rtpPortStart;

    @Value("${ims.media.rtp-port-range.end:20000}")
    private int rtpPortEnd;

    @Value("${ims.media.relay.host:127.0.0.1}")
    private String relayHost;

    @Value("${ims.media.srtp.crypto:AES_CM_128_HMAC_SHA1_80}")
    private String srtpCryptoSuite;

    private final Map<String, MediaSession> mediaSessions = new ConcurrentHashMap<>();
    private final Map<String, RtpRelay> rtpRelays = new ConcurrentHashMap<>();
    private final Set<Integer> allocatedPorts = ConcurrentHashMap.newKeySet();
    private final AtomicInteger portCounter = new AtomicInteger(0);

    private static final Pattern SDP_CONNECTION_PATTERN =
            Pattern.compile("c=IN IP4 (\\S+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SDP_MEDIA_PATTERN =
            Pattern.compile("m=(\\w+) (\\d+) (\\w+)(?:/(\\d+))?", Pattern.CASE_INSENSITIVE);
    private static final Pattern SDP_CODEC_PATTERN =
            Pattern.compile("a=rtpmap:(\\d+) (\\S+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern SDP_CRYPTO_PATTERN =
            Pattern.compile("a=crypto:(\\d+) (\\S+) (\\S+)", Pattern.CASE_INSENSITIVE);

    public MediaSession createMediaSession(String sdpOffer, List<String> preferredCodecs, boolean srtpEnabled) {
        MediaSession session = MediaSession.create(sdpOffer);
        session.setOfferedCodecs(extractCodecs(sdpOffer));
        session.setSrtpEnabled(srtpEnabled);

        String selectedCodec = negotiateCodec(session.getOfferedCodecs(), preferredCodecs);
        session.setSelectedCodec(selectedCodec);
        session.setNegotiatedCodecs(selectedCodec != null ?
                List.of(selectedCodec) : session.getOfferedCodecs());

        int[] ports = allocateRtpPorts();
        session.setLocalRtpPort(ports[0]);
        session.setLocalRtcpPort(ports[1]);

        String remoteHost = extractRemoteHost(sdpOffer);
        session.setRemoteHost(remoteHost);

        String sdpAnswer = buildSdpAnswer(session, srtpEnabled);
        session.setSdpAnswer(sdpAnswer);
        session.setState(MediaSession.MediaState.NEGOTIATED);

        mediaSessions.put(session.getMediaSessionId(), session);
        log.info("Created media session: {} codec={} ports={}/{}",
                session.getMediaSessionId(), selectedCodec, ports[0], ports[1]);
        return session;
    }

    public Optional<MediaSession> getMediaSession(String sessionId) {
        return Optional.ofNullable(mediaSessions.get(sessionId));
    }

    public void destroyMediaSession(String sessionId) {
        MediaSession session = mediaSessions.remove(sessionId);
        if (session != null) {
            releaseRtpPort(session.getLocalRtpPort());
            session.setState(MediaSession.MediaState.DESTROYED);
            log.info("Destroyed media session: {}", sessionId);
        }
    }

    public RtpRelay createRtpRelay(String sourceSdp, String destinationSdp, boolean srtpEnabled, String relayType) {
        RtpRelay relay = RtpRelay.create(sourceSdp, destinationSdp, relayType);
        int[] ports = allocateRtpPorts();
        relay.setLocalRtpPort(ports[0]);
        relay.setLocalRtcpPort(ports[1]);
        relay.setSrtpEnabled(srtpEnabled);

        String localSdp = buildRelaySdp(relay);
        relay.setLocalSdp(localSdp);
        relay.setState(RtpRelay.RelayState.ACTIVE);

        rtpRelays.put(relay.getRelayId(), relay);
        log.info("Created RTP relay: {} type={} localPort={}", relay.getRelayId(), relayType, ports[0]);
        return relay;
    }

    public void destroyRtpRelay(String relayId) {
        RtpRelay relay = rtpRelays.remove(relayId);
        if (relay != null) {
            releaseRtpPort(relay.getLocalRtpPort());
            relay.setState(RtpRelay.RelayState.DESTROYED);
            log.info("Destroyed RTP relay: {}", relayId);
        }
    }

    public RtpRelay bridgeMediaSessions(String sessionIdA, String sessionIdB) {
        MediaSession sessionA = mediaSessions.get(sessionIdA);
        MediaSession sessionB = mediaSessions.get(sessionIdB);
        if (sessionA == null || sessionB == null) {
            throw new IllegalArgumentException("Media sessions not found");
        }

        String bridgeSdp = buildBridgeSdp(sessionA, sessionB);
        RtpRelay relay = createRtpRelay(sessionA.getSdpOffer(), sessionB.getSdpOffer(), false, "bridge");
        relay.setMediaSessionIdA(sessionIdA);
        relay.setMediaSessionIdB(sessionIdB);
        relay.setLocalSdp(bridgeSdp);
        relay.setState(RtpRelay.RelayState.BRIDGED);

        sessionA.setState(MediaSession.MediaState.BRIDGED);
        sessionA.setBridgeGroupId(relay.getRelayId());
        sessionB.setState(MediaSession.MediaState.BRIDGED);
        sessionB.setBridgeGroupId(relay.getRelayId());

        log.info("Bridged media sessions: {} <-> {} via relay {}", sessionIdA, sessionIdB, relay.getRelayId());
        return relay;
    }

    public int[] allocateRtpPorts() {
        int rtpPort;
        int attempts = 0;
        do {
            int offset = portCounter.getAndIncrement();
            int range = rtpPortEnd - rtpPortStart;
            rtpPort = rtpPortStart + (offset % range);
            if (rtpPort % 2 != 0) rtpPort++;
            attempts++;
            if (attempts > range) {
                throw new IllegalStateException("No available RTP ports in range");
            }
        } while (!allocatedPorts.add(rtpPort));

        int rtcpPort = rtpPort + 1;
        allocatedPorts.add(rtcpPort);
        log.trace("Allocated RTP ports: {}/{}", rtpPort, rtcpPort);
        return new int[]{rtpPort, rtcpPort};
    }

    public void releaseRtpPort(int port) {
        allocatedPorts.remove(port);
        allocatedPorts.remove(port + 1);
    }

    public String playMedia(String mediaSessionId, String mediaUrl, int repeatCount) {
        MediaSession session = mediaSessions.get(mediaSessionId);
        if (session == null) {
            throw new IllegalArgumentException("Media session not found: " + mediaSessionId);
        }
        session.setState(MediaSession.MediaState.PLAYING);
        session.touch();
        String playJobId = UUID.randomUUID().toString();
        log.info("Playing media on session {}: url={} repeat={} job={}",
                mediaSessionId, mediaUrl, repeatCount, playJobId);
        return playJobId;
    }

    public void stopMedia(String mediaSessionId, String playJobId) {
        MediaSession session = mediaSessions.get(mediaSessionId);
        if (session != null) {
            session.setState(MediaSession.MediaState.ACTIVE);
            session.touch();
            log.info("Stopped media play on session {} job={}", mediaSessionId, playJobId);
        }
    }

    public int getAllocatedPortCount() { return allocatedPorts.size(); }
    public int getActiveSessionCount() { return mediaSessions.size(); }
    public int getActiveRelayCount() { return rtpRelays.size(); }

    private String negotiateCodec(List<String> offeredCodecs, List<String> preferredCodecs) {
        if (preferredCodecs == null || preferredCodecs.isEmpty()) {
            return offeredCodecs.isEmpty() ? null : offeredCodecs.get(0);
        }
        for (String preferred : preferredCodecs) {
            for (String offered : offeredCodecs) {
                if (offered.equalsIgnoreCase(preferred) ||
                        offered.toUpperCase().contains(preferred.toUpperCase()) ||
                        preferred.toUpperCase().contains(offered.toUpperCase())) {
                    return preferred;
                }
            }
        }
        return offeredCodecs.isEmpty() ? null : offeredCodecs.get(0);
    }

    private String extractRemoteHost(String sdp) {
        Matcher m = SDP_CONNECTION_PATTERN.matcher(sdp);
        return m.find() ? m.group(1) : "0.0.0.0";
    }

    private List<String> extractCodecs(String sdp) {
        List<String> codecs = new ArrayList<>();
        Matcher m = SDP_CODEC_PATTERN.matcher(sdp);
        while (m.find()) {
            codecs.add(m.group(2));
        }
        return codecs;
    }

    private String buildSdpAnswer(MediaSession session, boolean srtpEnabled) {
        StringBuilder sb = new StringBuilder();
        sb.append("v=0\r\n");
        sb.append("o=tcpaas-ims 0 0 IN IP4 ").append(relayHost).append("\r\n");
        sb.append("s=IMS Media Session\r\n");
        sb.append("c=IN IP4 ").append(relayHost).append("\r\n");
        sb.append("t=0 0\r\n");
        String codec = session.getSelectedCodec() != null ? session.getSelectedCodec() : "PCMU";
        sb.append("m=audio ").append(session.getLocalRtpPort()).append(" RTP/AVP 0\r\n");
        sb.append("a=rtpmap:0 ").append(codec).append("/8000\r\n");
        sb.append("a=sendrecv\r\n");
        if (srtpEnabled) {
            sb.append("a=crypto:1 ").append(srtpCryptoSuite).append(" ")
                    .append(generateSrtpKey()).append("\r\n");
        }
        return sb.toString();
    }

    private String buildRelaySdp(RtpRelay relay) {
        StringBuilder sb = new StringBuilder();
        sb.append("v=0\r\n");
        sb.append("o=tcpaas-ims 0 0 IN IP4 ").append(relayHost).append("\r\n");
        sb.append("s=IMS RTP Relay\r\n");
        sb.append("c=IN IP4 ").append(relayHost).append("\r\n");
        sb.append("t=0 0\r\n");
        sb.append("m=audio ").append(relay.getLocalRtpPort()).append(" RTP/AVP 0\r\n");
        sb.append("a=rtpmap:0 PCMU/8000\r\n");
        sb.append("a=sendrecv\r\n");
        return sb.toString();
    }

    private String buildBridgeSdp(MediaSession a, MediaSession b) {
        StringBuilder sb = new StringBuilder();
        sb.append("v=0\r\n");
        sb.append("o=tcpaas-ims 0 0 IN IP4 ").append(relayHost).append("\r\n");
        sb.append("s=IMS Bridged Media\r\n");
        sb.append("c=IN IP4 ").append(relayHost).append("\r\n");
        sb.append("t=0 0\r\n");
        sb.append("m=audio 0 RTP/AVP 0\r\n");
        sb.append("a=rtpmap:0 PCMU/8000\r\n");
        sb.append("a=direction:both\r\n");
        return sb.toString();
    }

    private String generateSrtpKey() {
        byte[] key = new byte[16];
        ThreadLocalRandom.current().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}

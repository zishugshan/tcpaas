package com.tcpaas.ims.adapter.ims;

import com.tcpaas.ims.adapter.event.ImsEvent;
import com.tcpaas.ims.adapter.event.ImsEventPublisher;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImsCharging {

    private final ImsEventPublisher eventPublisher;

    @Value("${ims.charging.enabled:true}")
    private boolean chargingEnabled;

    @Value("${ims.charging.mode:offline}")
    private String chargingMode;

    private final ConcurrentHashMap<String, ChargingSession> chargingSessions = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        log.info("IMS Charging initialized: enabled={} mode={}", chargingEnabled, chargingMode);
    }

    public ChargingSession startCharging(String subscriberId, String sessionId,
                                          String serviceType, String callingParty,
                                          String calledParty) {
        if (!chargingEnabled) return null;

        ChargingSession cs = ChargingSession.create(subscriberId, sessionId, serviceType);
        cs.setCallingParty(callingParty);
        cs.setCalledParty(calledParty);
        cs.setState(ChargingState.ACTIVE);
        chargingSessions.put(cs.getChargingId(), cs);

        ImsEvent event = ImsEvent.create(ImsEvent.EventType.CHARGING_START,
                ImsEvent.EventSource.CHARGING_ENGINE, sessionId);
        event.getPayload().put("chargingId", cs.getChargingId());
        event.getPayload().put("subscriberId", subscriberId);
        event.getPayload().put("serviceType", serviceType);
        event.getPayload().put("callingParty", callingParty);
        event.getPayload().put("calledParty", calledParty);
        event.getPayload().put("chargingMode", chargingMode);
        eventPublisher.publishChargingEvent(event);

        log.debug("Charging started: {} for subscriber {} type {}",
                cs.getChargingId(), subscriberId, serviceType);
        return cs;
    }

    public void updateCharging(String chargingId, long durationMs, long bytesTransferred) {
        if (!chargingEnabled) return;

        ChargingSession cs = chargingSessions.get(chargingId);
        if (cs != null) {
            cs.setDurationMs(durationMs);
            cs.setBytesTransferred(bytesTransferred);
            cs.touch();

            ImsEvent event = ImsEvent.create(ImsEvent.EventType.CHARGING_INTERIM,
                    ImsEvent.EventSource.CHARGING_ENGINE, cs.getSessionId());
            event.getPayload().put("chargingId", chargingId);
            event.getPayload().put("durationMs", durationMs);
            event.getPayload().put("bytesTransferred", bytesTransferred);
            eventPublisher.publishChargingEvent(event);
        }
    }

    public void stopCharging(String chargingId) {
        if (!chargingEnabled || chargingId == null) return;

        ChargingSession cs = chargingSessions.remove(chargingId);
        if (cs != null) {
            cs.setState(ChargingState.STOPPED);

            ImsEvent event = ImsEvent.create(ImsEvent.EventType.CHARGING_STOP,
                    ImsEvent.EventSource.CHARGING_ENGINE, cs.getSessionId());
            event.getPayload().put("chargingId", chargingId);
            event.getPayload().put("durationMs", cs.getDurationMs());
            event.getPayload().put("bytesTransferred", cs.getBytesTransferred());
            event.getPayload().put("chargingMode", chargingMode);
            eventPublisher.publishChargingEvent(event);

            log.debug("Charging stopped: {} duration={}ms", chargingId, cs.getDurationMs());
        }
    }

    public Optional<ChargingSession> getChargingSession(String chargingId) {
        return Optional.ofNullable(chargingSessions.get(chargingId));
    }

    public int getActiveChargingSessions() {
        return chargingSessions.size();
    }

    public static class ChargingSession {
        private final String chargingId;
        private final String subscriberId;
        private final String sessionId;
        private final String serviceType;
        private String callingParty;
        private String calledParty;
        private ChargingState state;
        private long durationMs;
        private long bytesTransferred;
        private final long createdTimestamp;
        private long lastActivityTimestamp;

        private ChargingSession(String subscriberId, String sessionId, String serviceType) {
            this.chargingId = UUID.randomUUID().toString();
            this.subscriberId = subscriberId;
            this.sessionId = sessionId;
            this.serviceType = serviceType;
            this.state = ChargingState.INITIAL;
            this.createdTimestamp = System.currentTimeMillis();
            this.lastActivityTimestamp = System.currentTimeMillis();
        }

        public static ChargingSession create(String subscriberId, String sessionId, String serviceType) {
            return new ChargingSession(subscriberId, sessionId, serviceType);
        }

        public void touch() { this.lastActivityTimestamp = System.currentTimeMillis(); }

        public String getChargingId() { return chargingId; }
        public String getSubscriberId() { return subscriberId; }
        public String getSessionId() { return sessionId; }
        public String getServiceType() { return serviceType; }
        public String getCallingParty() { return callingParty; }
        public void setCallingParty(String cp) { this.callingParty = cp; }
        public String getCalledParty() { return calledParty; }
        public void setCalledParty(String cp) { this.calledParty = cp; }
        public ChargingState getState() { return state; }
        public void setState(ChargingState cs) { this.state = cs; }
        public long getDurationMs() { return durationMs; }
        public void setDurationMs(long d) { this.durationMs = d; }
        public long getBytesTransferred() { return bytesTransferred; }
        public void setBytesTransferred(long b) { this.bytesTransferred = b; }
        public long getCreatedTimestamp() { return createdTimestamp; }
    }

    public enum ChargingState {
        INITIAL,
        ACTIVE,
        SUSPENDED,
        STOPPED,
        FAILED
    }
}

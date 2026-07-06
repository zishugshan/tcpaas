package com.tcpaas.ims.adapter.ims;

import com.tcpaas.ims.adapter.model.SipSession;
import com.tcpaas.ims.adapter.service.SipRoutingService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImsEmergencyHandler {

    private final SipRoutingService sipRoutingService;

    @Value("${ims.emergency.enabled:true}")
    private boolean emergencyEnabled;

    private final List<String> emergencyNumbers = new CopyOnWriteArrayList<>();

    @PostConstruct
    public void init() {
        if (emergencyEnabled) {
            emergencyNumbers.addAll(List.of("112", "911", "999", "110", "119"));
        }
        log.info("IMS Emergency Handler initialized: enabled={} numbers={}",
                emergencyEnabled, emergencyNumbers);
    }

    public boolean isEmergencyNumber(String phoneNumber) {
        if (!emergencyEnabled || phoneNumber == null) return false;
        String cleaned = phoneNumber.replaceAll("[\\s\\-()\\.]", "");
        for (String emergency : emergencyNumbers) {
            if (cleaned.equals(emergency) || cleaned.endsWith(emergency)) {
                return true;
            }
        }
        return false;
    }

    public EmergencyCallResult handleEmergencyCall(SipSession session, String phoneNumber) {
        if (!emergencyEnabled) {
            log.warn("Emergency handling disabled, rejecting call to: {}", phoneNumber);
            return EmergencyCallResult.builder()
                    .accepted(false)
                    .reason("Emergency handling disabled")
                    .build();
        }

        log.info("Handling emergency call to: {} session: {}", phoneNumber, session.getSessionId());

        String esqkUri = routeToEmergencyServices(phoneNumber);
        String lrfUri = queryLrfForLocation(phoneNumber);

        session.setApplicationServerState("EMERGENCY");

        return EmergencyCallResult.builder()
                .accepted(true)
                .esqkUri(esqkUri)
                .lrfUri(lrfUri)
                .routingNumber("+1" + phoneNumber)
                .build();
    }

    public void addEmergencyNumber(String number) {
        if (!emergencyNumbers.contains(number)) {
            emergencyNumbers.add(number);
            log.info("Added emergency number: {}", number);
        }
    }

    public void removeEmergencyNumber(String number) {
        emergencyNumbers.remove(number);
        log.info("Removed emergency number: {}", number);
    }

    public List<String> getEmergencyNumbers() {
        return List.copyOf(emergencyNumbers);
    }

    private String routeToEmergencyServices(String phoneNumber) {
        return "sip:esqk.tcpaas.ims.com:5060";
    }

    private String queryLrfForLocation(String phoneNumber) {
        return "sip:lrf.tcpaas.ims.com:5060";
    }

    public static class EmergencyCallResult {
        private final boolean accepted;
        private final String reason;
        private final String esqkUri;
        private final String lrfUri;
        private final String routingNumber;

        private EmergencyCallResult(boolean accepted, String reason, String esqkUri,
                                     String lrfUri, String routingNumber) {
            this.accepted = accepted;
            this.reason = reason;
            this.esqkUri = esqkUri;
            this.lrfUri = lrfUri;
            this.routingNumber = routingNumber;
        }

        public static EmergencyCallResultBuilder builder() {
            return new EmergencyCallResultBuilder();
        }

        public boolean isAccepted() { return accepted; }
        public String getReason() { return reason; }
        public String getEsqkUri() { return esqkUri; }
        public String getLrfUri() { return lrfUri; }
        public String getRoutingNumber() { return routingNumber; }

        public static class EmergencyCallResultBuilder {
            private boolean accepted;
            private String reason;
            private String esqkUri;
            private String lrfUri;
            private String routingNumber;

            EmergencyCallResultBuilder() {}

            public EmergencyCallResultBuilder accepted(boolean accepted) { this.accepted = accepted; return this; }
            public EmergencyCallResultBuilder reason(String reason) { this.reason = reason; return this; }
            public EmergencyCallResultBuilder esqkUri(String esqkUri) { this.esqkUri = esqkUri; return this; }
            public EmergencyCallResultBuilder lrfUri(String lrfUri) { this.lrfUri = lrfUri; return this; }
            public EmergencyCallResultBuilder routingNumber(String rn) { this.routingNumber = rn; return this; }
            public EmergencyCallResult build() {
                return new EmergencyCallResult(accepted, reason, esqkUri, lrfUri, routingNumber);
            }
        }
    }
}

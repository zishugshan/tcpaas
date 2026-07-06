package com.tcpaas.ims.adapter.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImsEvent {
    private String eventId;
    private EventType type;
    private EventSource source;
    private String correlationId;
    private String sessionId;
    private String subscriberId;
    private long timestamp;
    private Map<String, Object> payload;

    public enum EventType {
        SIP_REGISTRATION_REQUEST,
        SIP_REGISTRATION_SUCCESS,
        SIP_REGISTRATION_FAILURE,
        SIP_DEREGISTRATION,
        SIP_INVITE,
        SIP_CALL_ESTABLISHED,
        SIP_CALL_TERMINATED,
        SIP_CALL_FAILED,
        SIP_RINGING,
        SIP_ANSWERED,
        SIP_BYE,
        SIP_CANCEL,
        SIP_OPTIONS,
        SIP_MESSAGE,
        SIP_NOTIFY,
        SIP_REFER,

        DIAMETER_MAR_SENT,
        DIAMETER_MAA_RECEIVED,
        DIAMETER_ULR_SENT,
        DIAMETER_ULA_RECEIVED,
        DIAMETER_SAR_SENT,
        DIAMETER_SAA_RECEIVED,
        DIAMETER_LIR_SENT,
        DIAMETER_LIA_RECEIVED,
        DIAMETER_RAR_RECEIVED,
        DIAMETER_RAA_SENT,
        DIAMETER_ERROR,

        MEDIA_SESSION_CREATED,
        MEDIA_SESSION_DESTROYED,
        MEDIA_BRIDGE_CREATED,
        MEDIA_BRIDGE_DESTROYED,
        MEDIA_PLAY_STARTED,
        MEDIA_PLAY_STOPPED,
        MEDIA_RTP_PORT_ALLOCATED,
        MEDIA_RTP_PORT_RELEASED,

        CHARGING_START,
        CHARGING_INTERIM,
        CHARGING_STOP,
        CHARGING_EVENT,

        NETWORK_NODE_UP,
        NETWORK_NODE_DOWN,
        NETWORK_NODE_DEGRADED,

        SYSTEM_ERROR,
        SYSTEM_WARNING,
        SYSTEM_INFO
    }

    public enum EventSource {
        SIP_STACK,
        DIAMETER_STACK,
        MEDIA_ENGINE,
        CHARGING_ENGINE,
        REGISTRATION_HANDLER,
        CALL_CONTROL,
        HEALTH_CHECK,
        SYSTEM
    }

    public static ImsEvent create(EventType type, EventSource source, String correlationId) {
        return ImsEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .type(type)
                .source(source)
                .correlationId(correlationId)
                .timestamp(System.currentTimeMillis())
                .payload(new HashMap<>())
                .build();
    }

    public ImsEvent withPayload(String key, Object value) {
        if (this.payload == null) {
            this.payload = new HashMap<>();
        }
        this.payload.put(key, value);
        return this;
    }

    @SuppressWarnings("unchecked")
    public <T> T getPayloadValue(String key) {
        if (payload != null && payload.containsKey(key)) {
            return (T) payload.get(key);
        }
        return null;
    }
}

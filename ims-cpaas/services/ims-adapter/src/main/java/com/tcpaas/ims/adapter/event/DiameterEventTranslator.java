package com.tcpaas.ims.adapter.event;

import com.tcpaas.ims.adapter.model.DiameterMessage;
import org.springframework.stereotype.Component;

@Component
public class DiameterEventTranslator {

    public ImsEvent translateDiameterRequest(DiameterMessage message) {
        ImsEvent.EventType eventType = resolveCommandEventType(message.getCommandCode(), true);
        ImsEvent event = ImsEvent.create(eventType,
                ImsEvent.EventSource.DIAMETER_STACK,
                message.getSessionId());
        event.getPayload().put("commandCode", message.getCommandCode());
        event.getPayload().put("applicationId", message.getApplicationId());
        event.getPayload().put("hopByHopId", message.getHopByHopId());
        event.getPayload().put("endToEndId", message.getEndToEndId());
        event.getPayload().put("originHost", message.getOriginHost());
        event.getPayload().put("originRealm", message.getOriginRealm());
        event.getPayload().put("destinationHost", message.getDestinationHost());
        event.getPayload().put("destinationRealm", message.getDestinationRealm());
        event.getPayload().put("sessionId", message.getSessionId());
        event.getPayload().put("isRequest", true);
        return event;
    }

    public ImsEvent translateDiameterAnswer(DiameterMessage message) {
        ImsEvent.EventType eventType = resolveCommandEventType(message.getCommandCode(), false);
        ImsEvent event = ImsEvent.create(eventType,
                ImsEvent.EventSource.DIAMETER_STACK,
                message.getSessionId());
        event.getPayload().put("commandCode", message.getCommandCode());
        event.getPayload().put("applicationId", message.getApplicationId());
        event.getPayload().put("hopByHopId", message.getHopByHopId());
        event.getPayload().put("endToEndId", message.getEndToEndId());
        event.getPayload().put("resultCode", message.getResultCode());
        event.getPayload().put("originHost", message.getOriginHost());
        event.getPayload().put("originRealm", message.getOriginRealm());
        event.getPayload().put("sessionId", message.getSessionId());
        event.getPayload().put("isRequest", false);
        return event;
    }

    public ImsEvent translateDiameterError(DiameterMessage message, String errorMessage) {
        ImsEvent event = ImsEvent.create(
                ImsEvent.EventType.DIAMETER_ERROR,
                ImsEvent.EventSource.DIAMETER_STACK,
                message != null ? message.getSessionId() : null);
        event.getPayload().put("error", errorMessage);
        if (message != null) {
            event.getPayload().put("commandCode", message.getCommandCode());
            event.getPayload().put("resultCode", message.getResultCode());
            event.getPayload().put("originHost", message.getOriginHost());
        }
        return event;
    }

    private ImsEvent.EventType resolveCommandEventType(long commandCode, boolean isRequest) {
        if (isRequest) {
            return switch ((int) commandCode) {
                case 16777216 -> ImsEvent.EventType.DIAMETER_MAR_SENT;
                case 16777217 -> ImsEvent.EventType.DIAMETER_ULR_SENT;
                case 16777222 -> ImsEvent.EventType.DIAMETER_SAR_SENT;
                default -> ImsEvent.EventType.SYSTEM_INFO;
            };
        } else {
            return switch ((int) commandCode) {
                case 16777216 -> ImsEvent.EventType.DIAMETER_MAA_RECEIVED;
                case 16777217 -> ImsEvent.EventType.DIAMETER_ULA_RECEIVED;
                case 16777222 -> ImsEvent.EventType.DIAMETER_SAA_RECEIVED;
                default -> ImsEvent.EventType.SYSTEM_INFO;
            };
        }
    }
}

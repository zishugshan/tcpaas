package com.tcpaas.ims.adapter.event;

import com.tcpaas.ims.adapter.model.SipMessage;
import org.springframework.stereotype.Component;

@Component
public class SipEventTranslator {

    public ImsEvent translateSipRequest(SipMessage message) {
        String method = message.getMethod();
        ImsEvent.EventType eventType = resolveRequestEventType(method);
        ImsEvent event = ImsEvent.create(eventType, ImsEvent.EventSource.SIP_STACK, message.getCallId());
        event.getPayload().put("method", method);
        event.getPayload().put("requestUri", message.getRequestUri());
        event.getPayload().put("from", message.getFromHeader());
        event.getPayload().put("to", message.getToHeader());
        event.getPayload().put("callId", message.getCallId());
        event.getPayload().put("cseq", message.getCSeq());
        event.getPayload().put("contact", message.getContact());
        event.getPayload().put("userAgent", message.getUserAgent());
        event.getPayload().put("isRequest", true);
        return event;
    }

    public ImsEvent translateSipResponse(SipMessage message) {
        ImsEvent.EventType eventType = resolveResponseEventType(message.getStatusCode(), message.getMethod());
        ImsEvent event = ImsEvent.create(eventType, ImsEvent.EventSource.SIP_STACK, message.getCallId());
        event.getPayload().put("statusCode", message.getStatusCode());
        event.getPayload().put("reasonPhrase", message.getReasonPhrase());
        event.getPayload().put("method", message.getMethod());
        event.getPayload().put("from", message.getFromHeader());
        event.getPayload().put("to", message.getToHeader());
        event.getPayload().put("callId", message.getCallId());
        event.getPayload().put("cseq", message.getCSeq());
        event.getPayload().put("contact", message.getContact());
        event.getPayload().put("isRequest", false);
        return event;
    }

    public ImsEvent translateSipError(SipMessage message, String errorMessage) {
        ImsEvent event = ImsEvent.create(
                ImsEvent.EventType.SYSTEM_ERROR,
                ImsEvent.EventSource.SIP_STACK,
                message != null ? message.getCallId() : null);
        event.getPayload().put("error", errorMessage);
        if (message != null) {
            event.getPayload().put("method", message.getMethod());
            event.getPayload().put("statusCode", message.getStatusCode());
            event.getPayload().put("callId", message.getCallId());
        }
        return event;
    }

    private ImsEvent.EventType resolveRequestEventType(String method) {
        return switch (method.toUpperCase()) {
            case "REGISTER" -> ImsEvent.EventType.SIP_REGISTRATION_REQUEST;
            case "INVITE" -> ImsEvent.EventType.SIP_INVITE;
            case "BYE" -> ImsEvent.EventType.SIP_BYE;
            case "CANCEL" -> ImsEvent.EventType.SIP_CANCEL;
            case "OPTIONS" -> ImsEvent.EventType.SIP_OPTIONS;
            case "MESSAGE" -> ImsEvent.EventType.SIP_MESSAGE;
            case "NOTIFY" -> ImsEvent.EventType.SIP_NOTIFY;
            case "REFER" -> ImsEvent.EventType.SIP_REFER;
            default -> ImsEvent.EventType.SYSTEM_INFO;
        };
    }

    private ImsEvent.EventType resolveResponseEventType(int statusCode, String method) {
        if (statusCode >= 200 && statusCode < 300) {
            if ("REGISTER".equalsIgnoreCase(method)) {
                return ImsEvent.EventType.SIP_REGISTRATION_SUCCESS;
            }
            if ("INVITE".equalsIgnoreCase(method)) {
                return ImsEvent.EventType.SIP_CALL_ESTABLISHED;
            }
            if ("BYE".equalsIgnoreCase(method)) {
                return ImsEvent.EventType.SIP_CALL_TERMINATED;
            }
            return ImsEvent.EventType.SYSTEM_INFO;
        } else if (statusCode >= 100 && statusCode < 200) {
            if (statusCode == 180 || statusCode == 183) {
                return ImsEvent.EventType.SIP_RINGING;
            }
            return ImsEvent.EventType.SYSTEM_INFO;
        } else {
            if ("REGISTER".equalsIgnoreCase(method)) {
                return ImsEvent.EventType.SIP_REGISTRATION_FAILURE;
            }
            if ("INVITE".equalsIgnoreCase(method)) {
                return ImsEvent.EventType.SIP_CALL_FAILED;
            }
            return ImsEvent.EventType.SYSTEM_ERROR;
        }
    }
}

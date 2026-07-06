package com.tcpaas.ims.adapter.sip;

import lombok.extern.slf4j.Slf4j;

import javax.sip.PeerUnavailableException;
import javax.sip.address.AddressFactory;
import javax.sip.address.SipURI;
import javax.sip.address.URI;
import javax.sip.header.*;
import javax.sip.message.MessageFactory;
import javax.sip.message.Message;
import javax.sip.message.Request;
import java.text.ParseException;
import java.util.*;

@Slf4j
public class SipHeaderUtils {

    private SipHeaderUtils() {}

    public static String extractCallId(Message message) {
        CallIdHeader header = (CallIdHeader) message.getHeader(CallIdHeader.NAME);
        return header != null ? header.getCallId() : null;
    }

    public static String extractFromTag(Message message) {
        FromHeader from = (FromHeader) message.getHeader(FromHeader.NAME);
        return from != null ? from.getTag() : null;
    }

    public static String extractToTag(Message message) {
        ToHeader to = (ToHeader) message.getHeader(ToHeader.NAME);
        return to != null ? to.getTag() : null;
    }

    public static String extractCSeq(Message message) {
        CSeqHeader cseq = (CSeqHeader) message.getHeader(CSeqHeader.NAME);
        return cseq != null ? String.valueOf(cseq.getSeqNumber()) : null;
    }

    public static String extractContact(Message message) {
        ContactHeader contact = (ContactHeader) message.getHeader(ContactHeader.NAME);
        return contact != null ? contact.getAddress().toString() : null;
    }

    public static List<String> extractRouteSet(Message message) {
        List<String> routes = new ArrayList<>();
        ListIterator<RouteHeader> it = message.getHeaders(RouteHeader.NAME);
        while (it != null && it.hasNext()) {
            routes.add(it.next().getAddress().toString());
        }
        return routes;
    }

    public static List<String> extractRecordRoute(Message message) {
        List<String> routes = new ArrayList<>();
        ListIterator<RecordRouteHeader> it = message.getHeaders(RecordRouteHeader.NAME);
        while (it != null && it.hasNext()) {
            routes.add(it.next().getAddress().toString());
        }
        return routes;
    }

    public static String getHostFromSipUri(String sipUri) {
        if (sipUri == null) return null;
        try {
            int atIndex = sipUri.indexOf('@');
            if (atIndex >= 0) {
                String afterAt = sipUri.substring(atIndex + 1);
                int colonIndex = afterAt.indexOf(':');
                int semiIndex = afterAt.indexOf(';');
                int endIndex = afterAt.length();
                if (colonIndex > 0) endIndex = Math.min(endIndex, colonIndex);
                if (semiIndex > 0) endIndex = Math.min(endIndex, semiIndex);
                return afterAt.substring(0, endIndex);
            }
        } catch (Exception e) {
            log.warn("Failed to parse host from SIP URI: {}", sipUri);
        }
        return sipUri;
    }

    public static int getPortFromSipUri(String sipUri) {
        if (sipUri == null) return 5060;
        try {
            int atIndex = sipUri.indexOf('@');
            if (atIndex >= 0) {
                String afterAt = sipUri.substring(atIndex + 1);
                int colonIndex = afterAt.indexOf(':');
                int semiIndex = afterAt.indexOf(';');
                if (colonIndex > 0) {
                    int endIndex = semiIndex > 0 ? Math.min(colonIndex + 5, semiIndex) : colonIndex + 5;
                    return Integer.parseInt(afterAt.substring(colonIndex + 1, endIndex).trim());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse port from SIP URI: {}", sipUri);
        }
        return 5060;
    }

    public static String getTransportFromSipUri(String sipUri) {
        if (sipUri == null) return "UDP";
        int semiIndex = sipUri.indexOf(";transport=");
        if (semiIndex >= 0) {
            String transport = sipUri.substring(semiIndex + 11);
            int endIndex = transport.indexOf(';');
            if (endIndex > 0) transport = transport.substring(0, endIndex);
            return transport.toUpperCase();
        }
        return "UDP";
    }

    public static String buildBranchId() {
        return "z9hG4bK" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    public static String buildCallId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 20) + "@tcpaas.ims.com";
    }

    public static String buildTag() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    public static int extractExpires(Message message) {
        ExpiresHeader expires = (ExpiresHeader) message.getHeader(ExpiresHeader.NAME);
        return expires != null ? expires.getExpires() : 3600;
    }

    public static String extractUserAgent(Message message) {
        UserAgentHeader ua = (UserAgentHeader) message.getHeader(UserAgentHeader.NAME);
        return ua != null ? ua.toString() : null;
    }

    public static String extractContentType(Message message) {
        ContentTypeHeader ct = (ContentTypeHeader) message.getHeader(ContentTypeHeader.NAME);
        return ct != null ? ct.getContentType() : null;
    }

    public static String getBodyAsString(Message message) {
        ContentLengthHeader cl = (ContentLengthHeader) message.getHeader(ContentLengthHeader.NAME);
        if (cl != null && cl.getContentLength() > 0 && message.getRawContent() != null) {
            return new String(message.getRawContent());
        }
        return null;
    }
}

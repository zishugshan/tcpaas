package com.tcpaas.ims.adapter.sip;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.sip.Dialog;
import javax.sip.InvalidArgumentException;
import javax.sip.PeerUnavailableException;
import javax.sip.address.*;
import javax.sip.header.*;
import javax.sip.message.MessageFactory;
import javax.sip.message.Request;
import java.text.ParseException;
import java.util.Collections;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class SipRequestBuilder {

    private final MessageFactory messageFactory;
    private final AddressFactory addressFactory;
    private final HeaderFactory headerFactory;

    @Value("${ims.home-domain:ims.mnc034.mcc404.3gppnetwork.org}")
    private String homeDomain;

    public Request buildRegister(String fromUri, String toUri, String contactUri,
                                  String callId, String branchId, int cseq,
                                  int expires, String username, String password,
                                  String authHeader, List<String> routeHeaders) {
        try {
            SipURI requestUri = addressFactory.createSipURI(null, getHostFromSipUri(toUri));
            requestUri.setTransportParam("UDP");

            Address fromAddress = addressFactory.createAddress(
                    addressFactory.createSipURI(getUserFromSipUri(fromUri), getHostFromSipUri(fromUri)));
            FromHeader fromHeader = headerFactory.createFromHeader(fromAddress, SipHeaderUtils.buildTag());

            Address toAddress = addressFactory.createAddress(
                    addressFactory.createSipURI(getUserFromSipUri(toUri), getHostFromSipUri(toUri)));
            ToHeader toHeader = headerFactory.createToHeader(toAddress, null);

            CallIdHeader callIdHeader = headerFactory.createCallIdHeader(callId);
            CSeqHeader cSeqHeader = headerFactory.createCSeqHeader(cseq, Request.REGISTER);
            MaxForwardsHeader maxForwards = headerFactory.createMaxForwardsHeader(70);

            ViaHeader viaHeader = headerFactory.createViaHeader(
                    "0.0.0.0", 5060, "UDP", branchId);

            Request request = messageFactory.createRequest(
                    requestUri, Request.REGISTER, callIdHeader, cSeqHeader,
                    fromHeader, toHeader, Collections.singletonList(viaHeader), maxForwards);

            Address contactAddr = addressFactory.createAddress(contactUri);
            ContactHeader contactHeader = headerFactory.createContactHeader(contactAddr);
            request.addHeader(contactHeader);

            ExpiresHeader expiresHeader = headerFactory.createExpiresHeader(expires);
            request.addHeader(expiresHeader);

            if (routeHeaders != null && !routeHeaders.isEmpty()) {
                for (String route : routeHeaders) {
                    Address routeAddr = addressFactory.createAddress(route);
                    RouteHeader routeHeader = headerFactory.createRouteHeader(routeAddr);
                    request.addHeader(routeHeader);
                }
            }

            if (authHeader != null && !authHeader.isEmpty()) {
                AuthorizationHeader auth = headerFactory.createAuthorizationHeader(authHeader);
                request.addHeader(auth);
            }

            return request;
        } catch (Exception e) {
            log.error("Failed to build REGISTER request: {}", e.getMessage());
            throw new RuntimeException("Failed to build REGISTER request", e);
        }
    }

    public Request buildInvite(String fromUri, String toUri, String fromDisplay,
                                String toDisplay, String callId, String branchId,
                                int cseq, String sdpBody, String contactUri,
                                List<String> routeHeaders) {
        try {
            SipURI requestUri = addressFactory.createSipURI(
                    getUserFromSipUri(toUri), getHostFromSipUri(toUri));

            SipURI fromSipUri = addressFactory.createSipURI(
                    getUserFromSipUri(fromUri), getHostFromSipUri(fromUri));
            Address fromAddress = fromDisplay != null ?
                    addressFactory.createAddress(fromDisplay, fromSipUri) :
                    addressFactory.createAddress(fromSipUri);
            FromHeader fromHeader = headerFactory.createFromHeader(fromAddress, SipHeaderUtils.buildTag());

            SipURI toSipUri = addressFactory.createSipURI(
                    getUserFromSipUri(toUri), getHostFromSipUri(toUri));
            Address toAddress = toDisplay != null ?
                    addressFactory.createAddress(toDisplay, toSipUri) :
                    addressFactory.createAddress(toSipUri);
            ToHeader toHeader = headerFactory.createToHeader(toAddress, null);

            CallIdHeader callIdHeader = headerFactory.createCallIdHeader(callId);
            CSeqHeader cSeqHeader = headerFactory.createCSeqHeader(cseq, Request.INVITE);
            MaxForwardsHeader maxForwards = headerFactory.createMaxForwardsHeader(70);

            ViaHeader viaHeader = headerFactory.createViaHeader(
                    "0.0.0.0", 5060, "UDP", branchId);

            Request request = messageFactory.createRequest(
                    requestUri, Request.INVITE, callIdHeader, cSeqHeader,
                    fromHeader, toHeader, Collections.singletonList(viaHeader), maxForwards);

            if (contactUri != null) {
                Address contactAddr = addressFactory.createAddress(contactUri);
                ContactHeader contactHeader = headerFactory.createContactHeader(contactAddr);
                request.addHeader(contactHeader);
            }

            if (routeHeaders != null && !routeHeaders.isEmpty()) {
                for (String route : routeHeaders) {
                    Address routeAddr = addressFactory.createAddress(route);
                    RouteHeader routeHeader = headerFactory.createRouteHeader(routeAddr);
                    request.addHeader(routeHeader);
                }
            }

            ContentTypeHeader contentType = headerFactory.createContentTypeHeader("application", "sdp");
            request.setContent(sdpBody, contentType);

            return request;
        } catch (Exception e) {
            log.error("Failed to build INVITE request: {}", e.getMessage());
            throw new RuntimeException("Failed to build INVITE request", e);
        }
    }

    public Request buildBye( javax.sip.Dialog dialog, String branchId) {
        try {
            Request bye = dialog.createRequest(Request.BYE);
            ViaHeader via = headerFactory.createViaHeader("0.0.0.0", 5060, "UDP", branchId);
            bye.addHeader(via);
            return bye;
        } catch (Exception e) {
            log.error("Failed to build BYE request: {}", e.getMessage());
            throw new RuntimeException("Failed to build BYE request", e);
        }
    }

    public Request buildAck( javax.sip.Dialog dialog) {
        try {
            return dialog.createAck(0);
        } catch (Exception e) {
            log.error("Failed to build ACK request: {}", e.getMessage());
            throw new RuntimeException("Failed to build ACK request", e);
        }
    }

    public Request buildCancel(String originalCallId, int originalCseq,
                                String fromUri, String toUri, String branchId) {
        try {
            SipURI requestUri = addressFactory.createSipURI(
                    getUserFromSipUri(toUri), getHostFromSipUri(toUri));

            Address fromAddress = addressFactory.createAddress(
                    addressFactory.createSipURI(getUserFromSipUri(fromUri),
                            getHostFromSipUri(fromUri)));
            FromHeader fromHeader = headerFactory.createFromHeader(fromAddress, SipHeaderUtils.buildTag());

            Address toAddress = addressFactory.createAddress(
                    addressFactory.createSipURI(getUserFromSipUri(toUri),
                            getHostFromSipUri(toUri)));
            ToHeader toHeader = headerFactory.createToHeader(toAddress, null);

            CallIdHeader callIdHeader = headerFactory.createCallIdHeader(originalCallId);
            CSeqHeader cSeqHeader = headerFactory.createCSeqHeader(originalCseq, Request.CANCEL);
            MaxForwardsHeader maxForwards = headerFactory.createMaxForwardsHeader(70);

            ViaHeader viaHeader = headerFactory.createViaHeader(
                    "0.0.0.0", 5060, "UDP", branchId);

            return messageFactory.createRequest(
                    requestUri, Request.CANCEL, callIdHeader, cSeqHeader,
                    fromHeader, toHeader, Collections.singletonList(viaHeader), maxForwards);
        } catch (Exception e) {
            log.error("Failed to build CANCEL request: {}", e.getMessage());
            throw new RuntimeException("Failed to build CANCEL request", e);
        }
    }

    public Request buildOptions(String targetUri, String callId, String branchId) {
        try {
            SipURI requestUri = addressFactory.createSipURI(null, targetUri);
            FromHeader fromHeader = headerFactory.createFromHeader(
                    addressFactory.createAddress(
                            addressFactory.createSipURI("health", homeDomain)),
                    SipHeaderUtils.buildTag());
            ToHeader toHeader = headerFactory.createToHeader(
                    addressFactory.createAddress(
                            addressFactory.createSipURI("health", homeDomain)),
                    null);
            CallIdHeader callIdHeader = headerFactory.createCallIdHeader(callId);
            CSeqHeader cSeqHeader = headerFactory.createCSeqHeader(1, Request.OPTIONS);
            MaxForwardsHeader maxForwards = headerFactory.createMaxForwardsHeader(70);
            ViaHeader viaHeader = headerFactory.createViaHeader(
                    "0.0.0.0", 5060, "UDP", branchId);

            return messageFactory.createRequest(
                    requestUri, Request.OPTIONS, callIdHeader, cSeqHeader,
                    fromHeader, toHeader, Collections.singletonList(viaHeader), maxForwards);
        } catch (Exception e) {
            log.error("Failed to build OPTIONS request: {}", e.getMessage());
            throw new RuntimeException("Failed to build OPTIONS request", e);
        }
    }

    public Request buildMessage(String from, String to, String body,
                                  String fromDisplay, String contentType,
                                  String callId, String branchId, int cseq,
                                  List<String> routeHeaders) {
        try {
            String toUser = to;
            String toHost = homeDomain;
            if (to.contains("@")) {
                int atIndex = to.indexOf('@');
                toUser = to.substring(0, atIndex);
                toHost = to.substring(atIndex + 1);
            }
            if (toUser.startsWith("sip:")) {
                toUser = toUser.substring(4);
            }

            String fromUser = from;
            String fromHost = homeDomain;
            if (from.contains("@")) {
                int atIndex = from.indexOf('@');
                fromUser = from.substring(0, atIndex);
                fromHost = from.substring(atIndex + 1);
            }
            if (fromUser.startsWith("sip:")) {
                fromUser = fromUser.substring(4);
            }
            SipURI requestUri = addressFactory.createSipURI(toUser, toHost);
            SipURI fromSipUri = addressFactory.createSipURI(fromUser, fromHost);
            Address fromAddress = fromDisplay != null ?
                    addressFactory.createAddress(fromDisplay, fromSipUri) :
                    addressFactory.createAddress(fromSipUri);
            FromHeader fromHeader = headerFactory.createFromHeader(fromAddress, SipHeaderUtils.buildTag());

            SipURI toSipUri = addressFactory.createSipURI(toUser, toHost);
            Address toAddress = addressFactory.createAddress(toSipUri);
            ToHeader toHeader = headerFactory.createToHeader(toAddress, null);

            CallIdHeader callIdHeader = headerFactory.createCallIdHeader(callId);
            CSeqHeader cSeqHeader = headerFactory.createCSeqHeader(cseq, "MESSAGE");
            MaxForwardsHeader maxForwards = headerFactory.createMaxForwardsHeader(70);

            ViaHeader viaHeader = headerFactory.createViaHeader(
                    "0.0.0.0", 5060, "UDP", branchId);

            Request request = messageFactory.createRequest(
                    requestUri, "MESSAGE", callIdHeader, cSeqHeader,
                    fromHeader, toHeader, Collections.singletonList(viaHeader), maxForwards);

            if (routeHeaders != null && !routeHeaders.isEmpty()) {
                for (String route : routeHeaders) {
                    Address routeAddr = addressFactory.createAddress(route);
                    RouteHeader routeHeader = headerFactory.createRouteHeader(routeAddr);
                    request.addHeader(routeHeader);
                }
            }

            ContentTypeHeader ctHeader;
            if (contentType != null && !contentType.isEmpty()) {
                String[] parts = contentType.split("/", 2);
                ctHeader = headerFactory.createContentTypeHeader(parts[0], parts.length > 1 ? parts[1] : "plain");
            } else {
                ctHeader = headerFactory.createContentTypeHeader("text", "plain");
            }
            request.setContent(body, ctHeader);

            return request;
        } catch (Exception e) {
            log.error("Failed to build MESSAGE request: {}", e.getMessage());
            throw new RuntimeException("Failed to build MESSAGE request", e);
        }
    }

    private String getHostFromSipUri(String sipUri) {
        return SipHeaderUtils.getHostFromSipUri(sipUri);
    }

    private String getUserFromSipUri(String sipUri) {
        if (sipUri == null) return null;
        try {
            int colonIndex = sipUri.indexOf(':');
            int atIndex = sipUri.indexOf('@');
            if (colonIndex >= 0 && atIndex >= 0) {
                return sipUri.substring(colonIndex + 1, atIndex);
            }
        } catch (Exception e) {
            log.warn("Failed to extract user from SIP URI: {}", sipUri);
        }
        return sipUri;
    }
}

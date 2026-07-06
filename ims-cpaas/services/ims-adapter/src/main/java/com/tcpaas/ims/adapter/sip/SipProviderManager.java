package com.tcpaas.ims.adapter.sip;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.sip.*;
import javax.sip.message.Request;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class SipProviderManager implements SipListener {

    private final SipStack sipStack;
    private final SipSessionManager sessionManager;
    private final SipResponseHandler responseHandler;
    private final SipRequestBuilder requestBuilder;
    private final javax.sip.message.MessageFactory messageFactory;

    @Value("${sip.stack.transport.udp.enabled:true}")
    private boolean udpEnabled;

    @Value("${sip.stack.transport.udp.port:5060}")
    private int udpPort;

    @Value("${sip.stack.transport.tcp.enabled:true}")
    private boolean tcpEnabled;

    @Value("${sip.stack.transport.tcp.port:5062}")
    private int tcpPort;

    @Value("${sip.stack.transport.tls.enabled:false}")
    private boolean tlsEnabled;

    @Value("${sip.stack.transport.tls.port:5061}")
    private int tlsPort;

    @Getter
    private SipProvider udpProvider;
    @Getter
    private SipProvider tcpProvider;
    @Getter
    private SipProvider tlsProvider;

    private final Map<String, SipProvider> providerMap = new ConcurrentHashMap<>();
    private final List<ListeningPoint> listeningPoints = new ArrayList<>();

    @PostConstruct
    public void init() throws Exception {
        if (udpEnabled) {
            udpProvider = createProvider("UDP", udpPort);
            providerMap.put("UDP", udpProvider);
        }
        if (tcpEnabled) {
            tcpProvider = createProvider("TCP", tcpPort);
            providerMap.put("TCP", tcpProvider);
        }
        if (tlsEnabled) {
            tlsProvider = createProvider("TLS", tlsPort);
            providerMap.put("TLS", tlsProvider);
        }
        log.info("SIP Provider Manager initialized: UDP={} TCP={} TLS={}",
                udpEnabled, tcpEnabled, tlsEnabled);
    }

    @PreDestroy
    public void destroy() {
        for (SipProvider provider : providerMap.values()) {
            provider.removeSipListener(this);
        }
        for (ListeningPoint lp : listeningPoints) {
            try {
                sipStack.deleteListeningPoint(lp);
            } catch (Exception e) {
                log.warn("Failed to delete listening point: {}", e.getMessage());
            }
        }
        sipStack.stop();
        log.info("SIP Provider Manager destroyed");
    }

    private SipProvider createProvider(String transport, int port) throws Exception {
        ListeningPoint lp = sipStack.createListeningPoint("0.0.0.0", port, transport);
        listeningPoints.add(lp);
        SipProvider provider = sipStack.createSipProvider(lp);
        provider.addSipListener(this);
        provider.setAutomaticDialogSupportEnabled(false);
        log.info("Created SIP {} provider on port {}", transport, port);
        return provider;
    }

    public SipProvider getProvider(String transport) {
        SipProvider provider = providerMap.get(transport.toUpperCase());
        if (provider == null) {
            provider = providerMap.get("UDP");
        }
        return provider;
    }

    public SipProvider getDefaultProvider() {
        return udpProvider != null ? udpProvider :
                tcpProvider != null ? tcpProvider : tlsProvider;
    }

    public ClientTransaction sendRequest(Request request, String transport) throws Exception {
        SipProvider provider = getProvider(transport);
        if (provider == null) {
            throw new IllegalStateException("No SIP provider for transport: " + transport);
        }
        ClientTransaction tx = provider.getNewClientTransaction(request);
        tx.sendRequest();
        return tx;
    }

    public ServerTransaction sendResponse(javax.sip.message.Response response,
                                           javax.sip.message.Request request,
                                           String transport) throws Exception {
        SipProvider provider = getProvider(transport);
        if (provider == null) {
            throw new IllegalStateException("No SIP provider for transport: " + transport);
        }
        ServerTransaction tx = provider.getNewServerTransaction(request);
        tx.sendResponse(response);
        return tx;
    }

    @Override
    public void processRequest(RequestEvent requestEvent) {
        Request request = requestEvent.getRequest();
        String method = request.getMethod();
        log.trace("Received SIP {} request: {}", method, request.getRequestURI());

        SipProvider provider = (SipProvider) requestEvent.getSource();
        String callId = SipHeaderUtils.extractCallId(request);

        try {
            if (Request.REGISTER.equals(method)) {
                handleRegister(requestEvent, provider);
            } else if (Request.INVITE.equals(method)) {
                handleInvite(requestEvent, provider);
            } else if (Request.BYE.equals(method)) {
                handleBye(requestEvent, provider);
            } else if (Request.CANCEL.equals(method)) {
                handleCancel(requestEvent, provider);
            } else if (Request.ACK.equals(method)) {
                handleAck(requestEvent, provider);
            } else if (Request.OPTIONS.equals(method)) {
                handleOptions(requestEvent, provider);
            } else if ("MESSAGE".equals(method)) {
                handleMessage(requestEvent, provider);
            } else {
                sendMethodNotAllowed(requestEvent, provider);
            }
        } catch (Exception e) {
            log.error("Error processing SIP request {}: {}", method, e.getMessage(), e);
            try {
                sendServerInternalError(requestEvent, provider);
            } catch (Exception ex) {
                log.error("Failed to send error response: {}", ex.getMessage());
            }
        }
    }

    @Override
    public void processResponse(ResponseEvent responseEvent) {
        try {
            responseHandler.handleResponse(responseEvent);
        } catch (Exception e) {
            log.error("Error processing SIP response: {}", e.getMessage(), e);
        }
    }

    @Override
    public void processTimeout(TimeoutEvent timeoutEvent) {
        String callId = null;
        String method = null;
        if (timeoutEvent.isServerTransaction()) {
            Transaction tx = timeoutEvent.getServerTransaction();
            if (tx != null && tx.getRequest() != null) {
                callId = SipHeaderUtils.extractCallId(tx.getRequest());
                method = tx.getRequest().getMethod();
            }
        } else {
            Transaction tx = timeoutEvent.getClientTransaction();
            if (tx != null && tx.getRequest() != null) {
                callId = SipHeaderUtils.extractCallId(tx.getRequest());
                method = tx.getRequest().getMethod();
            }
        }
        log.warn("SIP timeout for call={} method={}", callId, method);
        responseHandler.handleTimeout(callId, method);
    }

    @Override
    public void processIOException(IOExceptionEvent exceptionEvent) {
        log.error("SIP IO exception: host={} port={} transport={}",
                exceptionEvent.getHost(), exceptionEvent.getPort(),
                exceptionEvent.getTransport());
        responseHandler.handleError(null, null, "IO Exception: " + exceptionEvent);
    }

    @Override
    public void processTransactionTerminated(TransactionTerminatedEvent event) {
        if (event.isServerTransaction()) {
            log.trace("Server transaction terminated: {}", event.getServerTransaction());
        } else {
            log.trace("Client transaction terminated: {}", event.getClientTransaction());
        }
    }

    @Override
    public void processDialogTerminated(DialogTerminatedEvent event) {
        Dialog dialog = event.getDialog();
        log.trace("Dialog terminated: {}", dialog != null ? dialog.getDialogId() : "null");
        if (dialog != null) {
            List<com.tcpaas.ims.adapter.model.SipSession> sessions =
                    sessionManager.getSessionsByDialog(dialog.getDialogId());
            for (com.tcpaas.ims.adapter.model.SipSession session : sessions) {
                session.setState(com.tcpaas.ims.adapter.model.SipSession.SessionState.TERMINATED);
                sessionManager.updateSession(session);
            }
        }
    }

    private void handleRegister(RequestEvent requestEvent, SipProvider provider) throws Exception {
        javax.sip.message.Response response = messageFactory.createResponse(200, requestEvent.getRequest());
        provider.sendResponse(response);
    }

    private void handleInvite(RequestEvent requestEvent, SipProvider provider) throws Exception {
        javax.sip.message.Response trying = messageFactory.createResponse(100, requestEvent.getRequest());
        provider.sendResponse(trying);

        javax.sip.message.Response ringing = messageFactory.createResponse(180, requestEvent.getRequest());
        provider.sendResponse(ringing);
    }

    private void handleBye(RequestEvent requestEvent, SipProvider provider) throws Exception {
        javax.sip.message.Response response = messageFactory.createResponse(200, requestEvent.getRequest());
        provider.sendResponse(response);
    }

    private void handleCancel(RequestEvent requestEvent, SipProvider provider) throws Exception {
        javax.sip.message.Response response = messageFactory.createResponse(200, requestEvent.getRequest());
        provider.sendResponse(response);
    }

    private void handleAck(RequestEvent requestEvent, SipProvider provider) {
    }

    private void handleOptions(RequestEvent requestEvent, SipProvider provider) throws Exception {
        javax.sip.message.Response response = messageFactory.createResponse(200, requestEvent.getRequest());
        provider.sendResponse(response);
    }

    private void handleMessage(RequestEvent requestEvent, SipProvider provider) throws Exception {
        log.info("Received SIP MESSAGE: {}", requestEvent.getRequest().getRequestURI());
        javax.sip.message.Response response = messageFactory.createResponse(200, requestEvent.getRequest());
        provider.sendResponse(response);
    }

    private void sendMethodNotAllowed(RequestEvent requestEvent, SipProvider provider) throws Exception {
        javax.sip.message.Response response = messageFactory.createResponse(405, requestEvent.getRequest());
        provider.sendResponse(response);
    }

    private void sendServerInternalError(RequestEvent requestEvent, SipProvider provider) throws Exception {
        javax.sip.message.Response response = messageFactory.createResponse(500, requestEvent.getRequest());
        provider.sendResponse(response);
    }
}

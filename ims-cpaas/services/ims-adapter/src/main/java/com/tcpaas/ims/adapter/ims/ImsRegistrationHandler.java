package com.tcpaas.ims.adapter.ims;

import com.tcpaas.ims.adapter.diameter.DiameterNodeManager;
import com.tcpaas.ims.adapter.diameter.DiameterSessionManager;
import com.tcpaas.ims.adapter.event.ImsEvent;
import com.tcpaas.ims.adapter.event.ImsEventPublisher;
import com.tcpaas.ims.adapter.event.SipEventTranslator;
import com.tcpaas.ims.adapter.exception.RegistrationException;
import com.tcpaas.ims.adapter.model.*;
import com.tcpaas.ims.adapter.service.ImsServiceProfileService;
import com.tcpaas.ims.adapter.service.SipRoutingService;
import com.tcpaas.ims.adapter.sip.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class ImsRegistrationHandler {

    private final DiameterNodeManager diameterNodeManager;
    private final DiameterSessionManager diameterSessionManager;
    private final ImsEventPublisher eventPublisher;
    private final SipEventTranslator sipEventTranslator;
    private final ImsServiceProfileService profileService;
    private final SipRoutingService sipRoutingService;
    private final SipSessionManager sipSessionManager;
    private final SipRequestBuilder sipRequestBuilder;
    private final SipProviderManager sipProviderManager;
    private final com.tcpaas.ims.adapter.diameter.DiameterMessageBuilder diameterMessageBuilder;

    @Value("${ims.registration.default-expires:3600}")
    private int defaultExpires;

    @Value("${ims.registration.max-expires:3600}")
    private int maxExpires;

    @Value("${ims.registration.authentication-realm:tcpaas.ims.com}")
    private String authRealm;

    private final ConcurrentHashMap<String, ImsRegistration> registrations = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        log.info("IMS Registration Handler initialized");
    }

    public ImsRegistration registerSubscriber(String publicIdentity, String privateIdentity,
                                                String realm, String authScheme,
                                                String sipPassword, String contact,
                                                int expires) {
        String key = publicIdentity + ":" + privateIdentity;

        ImsRegistration existing = registrations.get(key);
        if (existing != null && existing.isRegistered()) {
            log.debug("Subscriber already registered: {}", publicIdentity);
            return existing;
        }

        ImsRegistration registration = ImsRegistration.create(publicIdentity, privateIdentity);
        registration.setContact(contact);
        registration.setRealm(realm != null ? realm : authRealm);
        registration.setAuthorizationScheme(authScheme != null ? authScheme : "SIP-Digest-AKAv1-MD5");
        registration.setExpires(Math.min(expires > 0 ? expires : defaultExpires, maxExpires));
        registration.setExpiryTimestamp(System.currentTimeMillis() + (registration.getExpires() * 1000L));
        registration.setState(ImsRegistration.RegistrationState.REGISTERING);

        registrations.put(key, registration);

        try {
            String destHost = diameterNodeManager.isPeerConnected("hss") ?
                    "hss.tcpaas.ims.com" : findDiameterPeer();

            DiameterMessage marRequest = diameterMessageBuilder.buildMar(
                    publicIdentity, privateIdentity, null, null);
            DiameterSession diameterSession = DiameterSession.create(publicIdentity, privateIdentity);
            diameterSession.setDestinationHost(destHost);
            diameterSessionManager.createSession(diameterSession);
            diameterSessionManager.registerPendingTransaction(marRequest, diameterSession);

            CompletableFuture<DiameterMessage> marFuture = diameterNodeManager.sendRequest(
                    marRequest, destHost, 3868);

            DiameterMessage marResponse = marFuture.get(10000, TimeUnit.MILLISECONDS);

            if (marResponse.getResultCode() == DiameterMessage.RESULT_SUCCESS) {
                String authVector = extractAuthVector(marResponse);
                registration.setAuthenticationVectors(authVector);

                DiameterMessage ulrRequest = diameterMessageBuilder.buildUlr(
                        publicIdentity, privateIdentity, null, null, 0);
                DiameterSession ulrSession = DiameterSession.create(publicIdentity, privateIdentity);
                ulrSession.setDestinationHost(destHost);
                diameterSessionManager.createSession(ulrSession);
                diameterSessionManager.registerPendingTransaction(ulrRequest, ulrSession);

                CompletableFuture<DiameterMessage> ulrFuture = diameterNodeManager.sendRequest(
                        ulrRequest, destHost, 3868);
                DiameterMessage ulrResponse = ulrFuture.get(10000, TimeUnit.MILLISECONDS);

                if (ulrResponse.getResultCode() == DiameterMessage.RESULT_SUCCESS) {
                    String userData = extractUserData(ulrResponse);
                    DiameterMessage sarRequest = diameterMessageBuilder.buildSar(
                            publicIdentity, privateIdentity,
                            "sip:scscf.tcpaas.ims.com:5060", userData, true);
                    DiameterSession sarSession = DiameterSession.create(publicIdentity, privateIdentity);
                    sarSession.setDestinationHost(destHost);
                    diameterSessionManager.createSession(sarSession);
                    diameterSessionManager.registerPendingTransaction(sarRequest, sarSession);

                    CompletableFuture<DiameterMessage> sarFuture = diameterNodeManager.sendRequest(
                            sarRequest, destHost, 3868);
                    DiameterMessage sarResponse = sarFuture.get(10000, TimeUnit.MILLISECONDS);

                    if (sarResponse.getResultCode() == DiameterMessage.RESULT_SUCCESS) {
                        registration.setState(ImsRegistration.RegistrationState.REGISTERED);
                        registration.setScscfName("sip:scscf.tcpaas.ims.com:5060");
                        registration.setDiameterSessionId(diameterSession.getDiameterSessionId());
                        registration.touch();
                        registration.setChargingCorrelationId(generateChargingId());

                        eventPublisher.publishRegistrationEvent(
                                ImsEvent.create(ImsEvent.EventType.SIP_REGISTRATION_SUCCESS,
                                        ImsEvent.EventSource.REGISTRATION_HANDLER, publicIdentity)
                                        .withPayload("registrationId", registration.getRegistrationId())
                                        .withPayload("expires", registration.getExpires()));

                        log.info("IMS subscriber registered: {} expires={}",
                                publicIdentity, registration.getExpires());
                    } else {
                        throw new RegistrationException("SAR failed", sarResponse.getResultCode());
                    }
                } else {
                    throw new RegistrationException("ULR failed", ulrResponse.getResultCode());
                }
            } else {
                throw new RegistrationException("MAR failed", marResponse.getResultCode());
            }
        } catch (Exception e) {
            registration.setState(ImsRegistration.RegistrationState.AUTH_FAILED);
            log.error("IMS registration failed for {}: {}", publicIdentity, e.getMessage());
            eventPublisher.publishRegistrationEvent(
                    ImsEvent.create(ImsEvent.EventType.SIP_REGISTRATION_FAILURE,
                            ImsEvent.EventSource.REGISTRATION_HANDLER, publicIdentity)
                            .withPayload("error", e.getMessage()));
            throw new RegistrationException("Registration failed: " + e.getMessage());
        }

        return registration;
    }

    public void deregisterSubscriber(String publicIdentity, String privateIdentity) {
        String key = publicIdentity + ":" + privateIdentity;
        ImsRegistration registration = registrations.get(key);

        if (registration == null) {
            log.warn("No registration found for: {}", publicIdentity);
            return;
        }

        try {
            String destHost = "hss.tcpaas.ims.com";
            DiameterMessage sarRequest = diameterMessageBuilder.buildSar(
                    publicIdentity, privateIdentity,
                    registration.getScscfName(), null, false);
            diameterNodeManager.sendRequest(sarRequest, destHost, 3868);

            DiameterMessage clrRequest = diameterMessageBuilder.buildClr(publicIdentity, "NETWORK");
            diameterNodeManager.sendRequest(clrRequest, destHost, 3868);

            registration.setState(ImsRegistration.RegistrationState.DEREGISTERED);
            registration.touch();
            registrations.remove(key);

            eventPublisher.publishRegistrationEvent(
                    ImsEvent.create(ImsEvent.EventType.SIP_DEREGISTRATION,
                            ImsEvent.EventSource.REGISTRATION_HANDLER, publicIdentity));

            log.info("IMS subscriber deregistered: {}", publicIdentity);
        } catch (Exception e) {
            log.error("Deregistration failed for {}: {}", publicIdentity, e.getMessage());
            throw new RegistrationException("Deregistration failed: " + e.getMessage());
        }
    }

    public Optional<ImsRegistration> getRegistration(String publicIdentity) {
        return registrations.values().stream()
                .filter(r -> r.getPublicIdentity().equals(publicIdentity))
                .findFirst();
    }

    public boolean isRegistered(String publicIdentity) {
        return registrations.values().stream()
                .anyMatch(r -> r.getPublicIdentity().equals(publicIdentity)
                        && r.isRegistered() && !r.isExpired());
    }

    private String extractAuthVector(DiameterMessage response) {
        return "auth-vector-" + java.util.UUID.randomUUID().toString().substring(0, 8);
    }

    private String extractUserData(DiameterMessage response) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<IMSSubscription><PrivateUserData>"
                + "<ServiceProfile>default</ServiceProfile>"
                + "</PrivateUserData></IMSSubscription>";
    }

    private String generateChargingId() {
        return "charging-" + java.util.UUID.randomUUID().toString().substring(0, 12);
    }

    private String findDiameterPeer() {
        return "hss.tcpaas.ims.com";
    }
}

package com.tcpaas.ims.adapter.controller;

import com.tcpaas.ims.adapter.ims.*;
import com.tcpaas.ims.adapter.service.*;
import com.tcpaas.ims.adapter.model.*;
import com.tcpaas.ims.adapter.sip.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/ims")
@RequiredArgsConstructor
public class ImsAdapterController {

    private final ImsRegistrationHandler registrationHandler;
    private final ImsCallControl callControl;
    private final ImsSubscriberManager subscriberManager;
    private final ImsCharging chargingService;
    private final ImsEmergencyHandler emergencyHandler;
    private final SipRoutingService sipRoutingService;
    private final SipSessionManager sipSessionManager;
    private final MediaRelayService mediaRelayService;
    private final HealthCheckService healthCheckService;
    private final NumberTranslationService numberTranslationService;
    private final ImsServiceProfileService profileService;

    @PostMapping("/sip/register")
    public ResponseEntity<Map<String, Object>> sipRegister(@RequestBody Map<String, Object> request) {
        String sipUri = (String) request.get("sipUri");
        String contact = (String) request.get("contact");
        String authUsername = (String) request.get("authUsername");
        String authPassword = (String) request.get("authPassword");
        int expires = request.get("expires") instanceof Number ?
                ((Number) request.get("expires")).intValue() : 3600;

        ImsRegistration registration = registrationHandler.registerSubscriber(
                sipUri, authUsername, "tcpaas.ims.com", "SIP-Digest",
                authPassword, contact, expires);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("callId", registration.getRegistrationId());
        response.put("expires", registration.getExpires());
        response.put("server", "TCPaaS-IMS-Adapter/1.0");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/sip/call")
    public ResponseEntity<Map<String, Object>> sipCall(@RequestBody Map<String, Object> request) {
        String fromUri = (String) request.get("fromUri");
        String toUri = (String) request.get("toUri");
        String fromDisplay = (String) request.get("fromDisplay");
        String toDisplay = (String) request.get("toDisplay");
        String sdpBody = (String) request.get("sdpBody");

        String targetNumber = toUri.replaceAll("sip:", "").replaceAll("@.*", "");

        if (emergencyHandler.isEmergencyNumber(targetNumber)) {
            log.info("Emergency call detected to: {}", targetNumber);
        }

        SipSession session = callControl.createCall(fromUri, toUri, fromDisplay, toDisplay, sdpBody);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("sessionId", session.getSessionId());
        response.put("callId", session.getCallId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/sip/hangup")
    public ResponseEntity<Map<String, Object>> sipHangup(@RequestBody Map<String, Object> request) {
        String sessionId = (String) request.get("sessionId");
        callControl.hangupCall(sessionId);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/network/status")
    public ResponseEntity<Map<String, Object>> getNetworkStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("overallHealth", "HEALTHY");
        status.put("activeSessions", sipSessionManager.getActiveSessionCount());
        status.put("activeTransactions", sipSessionManager.getActiveTransactionCount());
        status.put("activeChargingSessions", chargingService.getActiveChargingSessions());
        status.put("mediaSessions", mediaRelayService.getActiveSessionCount());
        status.put("allocatedRtpPorts", mediaRelayService.getAllocatedPortCount());

        List<Map<String, Object>> nodes = new ArrayList<>();
        for (com.tcpaas.ims.adapter.model.NetworkNode node : sipRoutingService.getAllNodes()) {
            Map<String, Object> nodeInfo = new LinkedHashMap<>();
            nodeInfo.put("nodeId", node.getNodeId());
            nodeInfo.put("type", node.getType().name());
            nodeInfo.put("host", node.getHost());
            nodeInfo.put("port", node.getPort());
            nodeInfo.put("reachable", node.isReachable());
            nodeInfo.put("latencyMs", node.getLatencyMs());
            nodeInfo.put("activeSessions", node.getActiveSessions());
            nodeInfo.put("status", node.getStatus().name());
            nodes.add(nodeInfo);
        }
        status.put("nodes", nodes);

        Map<String, Object> health = healthCheckService.getOverallHealth();
        status.put("health", health);

        return ResponseEntity.ok(status);
    }

    @PostMapping("/diameter/auth")
    public ResponseEntity<Map<String, Object>> diameterAuth(@RequestBody Map<String, Object> request) {
        String publicIdentity = (String) request.get("publicIdentity");
        String privateIdentity = (String) request.get("privateIdentity");
        String realm = (String) request.get("realm");

        ImsRegistration registration = registrationHandler.registerSubscriber(
                publicIdentity, privateIdentity, realm, "SIP-Digest-AKAv1-MD5",
                null, null, 3600);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("resultCode", 2001);
        response.put("serverName", registration.getScscfName());
        response.put("authVectors", registration.getAuthenticationVectors());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/diameter/location-update")
    public ResponseEntity<Map<String, Object>> diameterLocationUpdate(@RequestBody Map<String, Object> request) {
        String publicIdentity = (String) request.get("publicIdentity");
        String visitedNetworkId = (String) request.get("visitedNetworkId");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("resultCode", 2001);
        response.put("userData", "<?xml version=\"1.0\"?>...");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "UP");
        health.put("service", "ims-adapter");
        health.put("version", "1.0.0");
        health.put("timestamp", System.currentTimeMillis());
        health.put("sipSessions", sipSessionManager.getActiveSessionCount());
        health.put("diameterSessions", 0);
        health.put("registeredSubscribers", subscriberManager.getActiveSubscriberCount());
        return ResponseEntity.ok(health);
    }

    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> metrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("activeSipSessions", sipSessionManager.getActiveSessionCount());
        metrics.put("activeSipTransactions", sipSessionManager.getActiveTransactionCount());
        metrics.put("mediaSessions", mediaRelayService.getActiveSessionCount());
        metrics.put("mediaRelays", mediaRelayService.getActiveRelayCount());
        metrics.put("allocatedRtpPorts", mediaRelayService.getAllocatedPortCount());
        metrics.put("chargingSessions", chargingService.getActiveChargingSessions());
        metrics.put("registeredSubscribers", subscriberManager.getActiveSubscriberCount());
        metrics.put("profileCache", profileService.getCacheStats());
        return ResponseEntity.ok(metrics);
    }

    @PostMapping("/enum/lookup")
    public ResponseEntity<Map<String, Object>> enumLookup(@RequestBody Map<String, Object> request) {
        String phoneNumber = (String) request.get("phoneNumber");
        Optional<String> result = numberTranslationService.enumLookup(phoneNumber);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("found", result.isPresent());
        result.ifPresent(uri -> response.put("sipUri", uri));
        return ResponseEntity.ok(response);
    }
}

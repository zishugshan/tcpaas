package com.tcpaas.voice.service;

import com.tcpaas.voice.dto.SipTrunkRequest;
import com.tcpaas.voice.dto.SipTrunkResponse;
import com.tcpaas.voice.exception.SipTrunkNotFoundException;
import com.tcpaas.voice.mapper.VoiceMapper;
import com.tcpaas.voice.model.SipTrunk;
import com.tcpaas.voice.repository.SipTrunkRepository;
import com.tcpaas.voice.repository.VoiceCallRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SipTrunkService {

    private final SipTrunkRepository sipTrunkRepository;
    private final VoiceCallRepository callRepository;
    private final VoiceMapper voiceMapper;

    @Transactional
    public SipTrunkResponse createSipTrunk(SipTrunkRequest request, String tenantId, String orgId, String projectId) {
        SipTrunk sipTrunk = voiceMapper.toSipTrunk(request);
        sipTrunk.setTenantId(tenantId);
        sipTrunk.setOrgId(orgId);
        sipTrunk.setProjectId(projectId);

        if (request.getCodecs() != null) {
            sipTrunk.setCodecs(String.join(",", request.getCodecs()));
        }
        if (request.getAcl() != null) {
            try {
                sipTrunk.setAcl(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(request.getAcl()));
            } catch (Exception e) {
                log.warn("Failed to serialize ACL", e);
            }
        }
        if (request.getCustomSipHeaders() != null) {
            try {
                sipTrunk.setCustomSipHeaders(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(request.getCustomSipHeaders()));
            } catch (Exception e) {
                log.warn("Failed to serialize custom SIP headers", e);
            }
        }
        if (request.getDnisRouting() != null) {
            try {
                sipTrunk.setDnisRouting(new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(request.getDnisRouting()));
            } catch (Exception e) {
                log.warn("Failed to serialize DNIS routing", e);
            }
        }

        sipTrunk = sipTrunkRepository.save(sipTrunk);
        log.info("SIP trunk created: trunkId={}, name={}", sipTrunk.getTrunkId(), request.getName());
        return voiceMapper.toSipTrunkResponse(sipTrunk);
    }

    public SipTrunkResponse getSipTrunk(String trunkId) {
        SipTrunk sipTrunk = sipTrunkRepository.findByTrunkId(trunkId)
                .orElseThrow(() -> new SipTrunkNotFoundException(trunkId));
        return voiceMapper.toSipTrunkResponse(sipTrunk);
    }

    public List<SipTrunkResponse> getAllSipTrunks(String tenantId) {
        return voiceMapper.toSipTrunkResponseList(sipTrunkRepository.findByTenantId(tenantId));
    }

    @Transactional
    public SipTrunkResponse updateSipTrunk(String trunkId, SipTrunkRequest request) {
        SipTrunk sipTrunk = sipTrunkRepository.findByTrunkId(trunkId)
                .orElseThrow(() -> new SipTrunkNotFoundException(trunkId));

        if (request.getName() != null) sipTrunk.setName(request.getName());
        if (request.getDescription() != null) sipTrunk.setDescription(request.getDescription());
        if (request.getHost() != null) sipTrunk.setHost(request.getHost());
        if (request.getPort() != null) sipTrunk.setPort(request.getPort());
        if (request.getTransport() != null) sipTrunk.setTransport(request.getTransport());
        if (request.getUsername() != null) sipTrunk.setUsername(request.getUsername());
        if (request.getPassword() != null) sipTrunk.setPassword(request.getPassword());
        if (request.getSipDomain() != null) sipTrunk.setSipDomain(request.getSipDomain());
        if (request.getOutboundProxy() != null) sipTrunk.setOutboundProxy(request.getOutboundProxy());
        if (request.getRegister() != null) sipTrunk.setRegister(request.getRegister());
        if (request.getRegistrationExpirySeconds() != null)
            sipTrunk.setRegistrationExpirySeconds(request.getRegistrationExpirySeconds());
        if (request.getEnabled() != null) sipTrunk.setEnabled(request.getEnabled());
        if (request.getMaxConcurrentCalls() != null)
            sipTrunk.setMaxConcurrentCalls(request.getMaxConcurrentCalls());
        if (request.getCodecs() != null)
            sipTrunk.setCodecs(String.join(",", request.getCodecs()));

        sipTrunk = sipTrunkRepository.save(sipTrunk);
        log.info("SIP trunk updated: trunkId={}", trunkId);
        return voiceMapper.toSipTrunkResponse(sipTrunk);
    }

    @Transactional
    public void deleteSipTrunk(String trunkId) {
        SipTrunk sipTrunk = sipTrunkRepository.findByTrunkId(trunkId)
                .orElseThrow(() -> new SipTrunkNotFoundException(trunkId));

        long activeCalls = callRepository.countBySipTrunkIdAndStatus(trunkId, com.tcpaas.voice.model.VoiceCallStatus.IN_PROGRESS);
        if (activeCalls > 0) {
            throw new IllegalStateException(
                    "Cannot delete trunk " + trunkId + " with " + activeCalls + " active calls");
        }

        sipTrunkRepository.delete(sipTrunk);
        log.info("SIP trunk deleted: trunkId={}", trunkId);
    }

    public SipTrunk authenticateTrunk(String username, String password, String host) {
        return sipTrunkRepository.findByTenantIdAndEnabled("default", true)
                .stream()
                .filter(t -> t.getUsername() != null && t.getUsername().equals(username))
                .filter(t -> t.getPassword() != null && t.getPassword().equals(password))
                .findFirst()
                .orElse(null);
    }

    public boolean canAcceptCall(String trunkId) {
        SipTrunk trunk = sipTrunkRepository.findByTrunkId(trunkId).orElse(null);
        if (trunk == null || !trunk.getEnabled()) return false;
        if (trunk.getMaxConcurrentCalls() == null) return true;
        long activeCalls = callRepository.countBySipTrunkIdAndStatus(
                trunkId, com.tcpaas.voice.model.VoiceCallStatus.IN_PROGRESS);
        return activeCalls < trunk.getMaxConcurrentCalls();
    }

    public String resolveOutboundRoute(String dnis, String tenantId) {
        List<SipTrunk> trunks = sipTrunkRepository.findByTenantIdAndEnabled(tenantId, true);
        for (SipTrunk trunk : trunks) {
            if (trunk.getDnisRouting() != null) {
                try {
                    Map<String, String> routing = new com.fasterxml.jackson.databind.ObjectMapper()
                            .readValue(trunk.getDnisRouting(),
                                    new com.fasterxml.jackson.core.type.TypeReference<Map<String, String>>() {});
                    for (Map.Entry<String, String> entry : routing.entrySet()) {
                        if (dnis.startsWith(entry.getKey())) {
                            return trunk.getTrunkId();
                        }
                    }
                } catch (Exception e) {
                    log.warn("Failed to parse DNIS routing for trunk {}", trunk.getTrunkId(), e);
                }
            }
        }
        return trunks.isEmpty() ? null : trunks.get(0).getTrunkId();
    }
}

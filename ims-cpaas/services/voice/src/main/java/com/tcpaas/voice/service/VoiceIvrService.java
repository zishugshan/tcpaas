package com.tcpaas.voice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcpaas.voice.dto.IvrFlowRequest;
import com.tcpaas.voice.dto.IvrFlowResponse;
import com.tcpaas.voice.event.VoiceEventPublisher;
import com.tcpaas.voice.exception.IvrFlowNotFoundException;
import com.tcpaas.voice.ivr.IvrEngine;
import com.tcpaas.voice.mapper.VoiceMapper;
import com.tcpaas.voice.model.IvrFlow;
import com.tcpaas.voice.repository.IvrFlowRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class VoiceIvrService {

    private final IvrFlowRepository ivrFlowRepository;
    private final VoiceMapper voiceMapper;
    private final ObjectMapper objectMapper;
    private final IvrEngine ivrEngine;
    private final VoiceEventPublisher eventPublisher;

    @Transactional
    public IvrFlowResponse createIvrFlow(IvrFlowRequest request, String tenantId, String orgId, String projectId) {
        if (ivrFlowRepository.existsByTenantIdAndName(tenantId, request.getName())) {
            throw new IllegalArgumentException("IVR flow with name '" + request.getName() + "' already exists");
        }

        IvrFlow ivrFlow = voiceMapper.toIvrFlow(request);
        ivrFlow.setTenantId(tenantId);
        ivrFlow.setOrgId(orgId);
        ivrFlow.setProjectId(projectId);

        if (request.getMenuOptions() != null) {
            try {
                ivrFlow.setMenuOptions(objectMapper.writeValueAsString(request.getMenuOptions()));
            } catch (Exception e) {
                throw new RuntimeException("Failed to serialize menu options", e);
            }
        } else {
            ivrFlow.setMenuOptions("{}");
        }

        ivrFlow = ivrFlowRepository.save(ivrFlow);
        log.info("IVR flow created: flowId={}, name={}", ivrFlow.getFlowId(), request.getName());
        return voiceMapper.toIvrFlowResponse(ivrFlow);
    }

    public IvrFlowResponse getIvrFlow(String flowId) {
        IvrFlow ivrFlow = ivrFlowRepository.findByFlowId(flowId)
                .orElseThrow(() -> new IvrFlowNotFoundException(flowId));
        return voiceMapper.toIvrFlowResponse(ivrFlow);
    }

    public List<IvrFlowResponse> getAllIvrFlows(String tenantId) {
        return voiceMapper.toIvrFlowResponseList(ivrFlowRepository.findByTenantId(tenantId));
    }

    @Transactional
    public IvrFlowResponse updateIvrFlow(String flowId, IvrFlowRequest request) {
        IvrFlow ivrFlow = ivrFlowRepository.findByFlowId(flowId)
                .orElseThrow(() -> new IvrFlowNotFoundException(flowId));

        if (request.getName() != null) ivrFlow.setName(request.getName());
        if (request.getDescription() != null) ivrFlow.setDescription(request.getDescription());
        if (request.getGreetingMessage() != null) ivrFlow.setGreetingMessage(request.getGreetingMessage());
        if (request.getGreetingAudioUrl() != null) ivrFlow.setGreetingAudioUrl(request.getGreetingAudioUrl());
        if (request.getFallbackMessage() != null) ivrFlow.setFallbackMessage(request.getFallbackMessage());
        if (request.getTimeoutSeconds() != null) ivrFlow.setTimeoutSeconds(request.getTimeoutSeconds());
        if (request.getMaxAttempts() != null) ivrFlow.setMaxAttempts(request.getMaxAttempts());
        if (request.getEnabled() != null) ivrFlow.setEnabled(request.getEnabled());
        if (request.getDefaultFlow() != null) ivrFlow.setDefaultFlow(request.getDefaultFlow());

        if (request.getMenuOptions() != null) {
            try {
                ivrFlow.setMenuOptions(objectMapper.writeValueAsString(request.getMenuOptions()));
            } catch (Exception e) {
                throw new RuntimeException("Failed to serialize menu options", e);
            }
        }

        ivrFlow = ivrFlowRepository.save(ivrFlow);
        log.info("IVR flow updated: flowId={}", flowId);
        return voiceMapper.toIvrFlowResponse(ivrFlow);
    }

    @Transactional
    public void deleteIvrFlow(String flowId) {
        IvrFlow ivrFlow = ivrFlowRepository.findByFlowId(flowId)
                .orElseThrow(() -> new IvrFlowNotFoundException(flowId));
        ivrFlowRepository.delete(ivrFlow);
        log.info("IVR flow deleted: flowId={}", flowId);
    }

    public IvrFlow getIvrFlowEntity(String flowId) {
        return ivrFlowRepository.findByFlowId(flowId)
                .orElseThrow(() -> new IvrFlowNotFoundException(flowId));
    }

    public IvrFlow getDefaultFlow(String tenantId) {
        return ivrFlowRepository.findByTenantIdAndDefaultFlow(tenantId, true)
                .orElse(null);
    }

    public Map<String, IvrFlowRequest.MenuOption> getMenuOptions(IvrFlow ivrFlow) {
        if (ivrFlow.getMenuOptions() == null || ivrFlow.getMenuOptions().isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(ivrFlow.getMenuOptions(),
                    new TypeReference<Map<String, IvrFlowRequest.MenuOption>>() {});
        } catch (Exception e) {
            log.error("Failed to parse menu options for IVR flow {}", ivrFlow.getFlowId(), e);
            return Map.of();
        }
    }

    public void processDtmfInput(String callId, String flowId, String digits) {
        ivrEngine.processDtmf(callId, flowId, digits);
    }

    public void executeIvrFlow(String callId, String flowId) {
        ivrEngine.executeFlow(callId, flowId);
    }
}

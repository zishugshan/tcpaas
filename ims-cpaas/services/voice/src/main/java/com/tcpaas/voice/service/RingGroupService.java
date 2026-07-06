package com.tcpaas.voice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tcpaas.voice.dto.RingGroupRequest;
import com.tcpaas.voice.dto.RingGroupResponse;
import com.tcpaas.voice.exception.RingGroupNotFoundException;
import com.tcpaas.voice.mapper.VoiceMapper;
import com.tcpaas.voice.model.RingGroup;
import com.tcpaas.voice.repository.RingGroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@RequiredArgsConstructor
@Slf4j
public class RingGroupService {

    private final RingGroupRepository ringGroupRepository;
    private final VoiceMapper voiceMapper;
    private final ObjectMapper objectMapper;

    private final Map<String, RingGroupState> ringGroupStates = new HashMap<>();

    @Transactional
    public RingGroupResponse createRingGroup(RingGroupRequest request, String tenantId, String orgId, String projectId) {
        RingGroup ringGroup = voiceMapper.toRingGroup(request);
        ringGroup.setTenantId(tenantId);
        ringGroup.setOrgId(orgId);
        ringGroup.setProjectId(projectId);

        if (request.getMembers() != null) {
            try {
                ringGroup.setMembers(objectMapper.writeValueAsString(request.getMembers()));
            } catch (Exception e) {
                throw new RuntimeException("Failed to serialize members", e);
            }
        }

        ringGroup = ringGroupRepository.save(ringGroup);
        log.info("Ring group created: ringGroupId={}, name={}, strategy={}",
                ringGroup.getRingGroupId(), request.getName(), request.getStrategy());
        return voiceMapper.toRingGroupResponse(ringGroup);
    }

    public RingGroupResponse getRingGroup(String ringGroupId) {
        RingGroup ringGroup = ringGroupRepository.findByRingGroupId(ringGroupId)
                .orElseThrow(() -> new RingGroupNotFoundException(ringGroupId));
        return voiceMapper.toRingGroupResponse(ringGroup);
    }

    public List<RingGroupResponse> getAllRingGroups(String tenantId) {
        return voiceMapper.toRingGroupResponseList(ringGroupRepository.findByTenantId(tenantId));
    }

    @Transactional
    public RingGroupResponse updateRingGroup(String ringGroupId, RingGroupRequest request) {
        RingGroup ringGroup = ringGroupRepository.findByRingGroupId(ringGroupId)
                .orElseThrow(() -> new RingGroupNotFoundException(ringGroupId));

        if (request.getName() != null) ringGroup.setName(request.getName());
        if (request.getDescription() != null) ringGroup.setDescription(request.getDescription());
        if (request.getStrategy() != null) ringGroup.setStrategy(request.getStrategy());
        if (request.getRingTimeoutSeconds() != null)
            ringGroup.setRingTimeoutSeconds(request.getRingTimeoutSeconds());
        if (request.getExtension() != null) ringGroup.setExtension(request.getExtension());
        if (request.getEnabled() != null) ringGroup.setEnabled(request.getEnabled());
        if (request.getMembers() != null) {
            try {
                ringGroup.setMembers(objectMapper.writeValueAsString(request.getMembers()));
            } catch (Exception e) {
                throw new RuntimeException("Failed to serialize members", e);
            }
        }

        ringGroup = ringGroupRepository.save(ringGroup);
        return voiceMapper.toRingGroupResponse(ringGroup);
    }

    @Transactional
    public void deleteRingGroup(String ringGroupId) {
        RingGroup ringGroup = ringGroupRepository.findByRingGroupId(ringGroupId)
                .orElseThrow(() -> new RingGroupNotFoundException(ringGroupId));
        ringGroupRepository.delete(ringGroup);
        ringGroupStates.remove(ringGroupId);
        log.info("Ring group deleted: ringGroupId={}", ringGroupId);
    }

    public List<RingGroupRequest.Member> getMembers(RingGroup ringGroup) {
        if (ringGroup.getMembers() == null || ringGroup.getMembers().isBlank()) return List.of();
        try {
            return objectMapper.readValue(ringGroup.getMembers(),
                    new TypeReference<List<RingGroupRequest.Member>>() {});
        } catch (Exception e) {
            log.error("Failed to parse members for ring group {}", ringGroup.getRingGroupId(), e);
            return List.of();
        }
    }

    public RingGroupRequest.Member getNextTarget(RingGroup ringGroup) {
        String strategy = ringGroup.getStrategy() != null ? ringGroup.getStrategy().toUpperCase() : "SEQUENTIAL";
        List<RingGroupRequest.Member> members = new ArrayList<>(getMembers(ringGroup));

        if (members.isEmpty()) return null;
        members.sort(Comparator.comparingInt(m -> m.getPriority() != null ? m.getPriority() : 0));

        RingGroupState state = ringGroupStates.computeIfAbsent(
                ringGroup.getRingGroupId(), k -> new RingGroupState());

        return switch (strategy) {
            case "SIMULTANEOUS" -> {
                yield null;
            }
            case "ROUND_ROBIN" -> {
                int index = state.getNextIndex().getAndUpdate(i -> (i + 1) % members.size());
                yield members.get(Math.max(0, index % members.size()));
            }
            default -> members.isEmpty() ? null : members.get(0);
        };
    }

    public List<RingGroupRequest.Member> getAllTargets(RingGroup ringGroup) {
        String strategy = ringGroup.getStrategy() != null ? ringGroup.getStrategy().toUpperCase() : "SEQUENTIAL";
        if ("SIMULTANEOUS".equals(strategy)) {
            return getMembers(ringGroup);
        }
        RingGroupRequest.Member first = getNextTarget(ringGroup);
        return first != null ? List.of(first) : List.of();
    }

    public void resetRingGroupState(String ringGroupId) {
        ringGroupStates.remove(ringGroupId);
    }

    private static class RingGroupState {
        private final AtomicInteger nextIndex = new AtomicInteger(0);

        public AtomicInteger getNextIndex() {
            return nextIndex;
        }
    }
}

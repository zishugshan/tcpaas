package com.tcpaas.ims.adapter.service;

import com.tcpaas.ims.adapter.model.ImsSubscriber;
import com.tcpaas.ims.adapter.model.ImsSubscriber.InitialFilterCriteria;
import com.tcpaas.ims.adapter.model.NetworkNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImsServiceProfileService {

    private final Map<String, ImsSubscriber.ServiceProfile> profileCache = new ConcurrentHashMap<>();
    private final Map<String, List<ImsSubscriber.InitialFilterCriteria>> ifcCache = new ConcurrentHashMap<>();
    private final SipRoutingService sipRoutingService;

    public void cacheProfile(String subscriberId, ImsSubscriber.ServiceProfile profile) {
        profileCache.put(subscriberId, profile);
        if (profile.getIfcs() != null) {
            ifcCache.put(subscriberId, profile.getIfcs().stream()
                    .sorted(Comparator.comparingInt(ImsSubscriber.InitialFilterCriteria::getPriority))
                    .collect(Collectors.toList()));
        }
        log.debug("Cached service profile for subscriber: {}", subscriberId);
    }

    public Optional<ImsSubscriber.ServiceProfile> getProfile(String subscriberId) {
        return Optional.ofNullable(profileCache.get(subscriberId));
    }

    public void evictProfile(String subscriberId) {
        profileCache.remove(subscriberId);
        ifcCache.remove(subscriberId);
    }

    public List<ImsSubscriber.InitialFilterCriteria> evaluateIfcs(
            String subscriberId, String method, List<String> sdpLines, String fromUri, String toUri) {
        List<ImsSubscriber.InitialFilterCriteria> ifcs = ifcCache.get(subscriberId);
        if (ifcs == null || ifcs.isEmpty()) {
            return Collections.emptyList();
        }
        List<ImsSubscriber.InitialFilterCriteria> matched = new ArrayList<>();
        for (ImsSubscriber.InitialFilterCriteria ifc : ifcs) {
            if (matchesTriggerPoint(ifc, method, sdpLines, fromUri, toUri)) {
                matched.add(ifc);
                log.debug("IFC matched: priority={} as={}", ifc.getPriority(), ifc.getApplicationServerName());
            }
        }
        return matched;
    }

    public Optional<NetworkNode> getApplicationServer(ImsSubscriber.InitialFilterCriteria ifc) {
        String asName = ifc.getApplicationServerName();
        if (asName != null && !asName.isEmpty()) {
            return sipRoutingService.selectNode("AS");
        }
        return Optional.empty();
    }

    private boolean matchesTriggerPoint(InitialFilterCriteria ifc, String method,
                                          List<String> sdpLines, String fromUri, String toUri) {
        if (ifc.getTriggerPoint() == null || ifc.getTriggerPoint().isEmpty()) {
            return false;
        }
        String tp = ifc.getTriggerPoint().toLowerCase();

        if (ifc.getMethodList() != null && !ifc.getMethodList().isEmpty()) {
            if (ifc.getMethodList().stream().noneMatch(m -> m.equalsIgnoreCase(method))) {
                return false;
            }
        }

        if (ifc.getHeaderList() != null && !ifc.getHeaderList().isEmpty()) {
            boolean headerMatch = ifc.getHeaderList().stream()
                    .anyMatch(h -> tp.contains(h.toLowerCase()));
            if (!headerMatch) return false;
        }

        if (ifc.getSessionCaseList() != null && !ifc.getSessionCaseList().isEmpty()) {
            boolean caseMatch = ifc.getSessionCaseList().stream()
                    .anyMatch(sc -> tp.contains(sc.toLowerCase()));
            if (!caseMatch) return false;
        }

        return true;
    }

    public void clearCache() {
        profileCache.clear();
        ifcCache.clear();
        log.info("Service profile cache cleared");
    }

    public Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("profilesCached", profileCache.size());
        stats.put("ifcEntries", ifcCache.size());
        return stats;
    }
}

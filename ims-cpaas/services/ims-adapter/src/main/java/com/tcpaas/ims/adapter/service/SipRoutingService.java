package com.tcpaas.ims.adapter.service;

import com.tcpaas.ims.adapter.model.NetworkNode;
import com.tcpaas.ims.adapter.model.SipMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sip.address.AddressFactory;
import javax.sip.address.SipURI;
import javax.sip.header.HeaderFactory;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class SipRoutingService {

    private final AddressFactory addressFactory;
    private final HeaderFactory headerFactory;
    private final NumberTranslationService numberTranslationService;

    private final Map<String, List<NetworkNode>> nodeRegistry = new ConcurrentHashMap<>();
    private final Map<String, NetworkNode> nodeById = new ConcurrentHashMap<>();

    @Value("${ims.home-domain:ims.mnc034.mcc404.3gppnetwork.org}")
    private String homeDomain;

    public void registerNode(NetworkNode node) {
        nodeById.put(node.getNodeId(), node);
        nodeRegistry.computeIfAbsent(node.getType().name(), k -> new CopyOnWriteArrayList<>())
                .add(node);
        log.info("Registered SIP node: {} type={} at {}:{}",
                node.getNodeId(), node.getType(), node.getHost(), node.getPort());
    }

    public void unregisterNode(String nodeId) {
        NetworkNode node = nodeById.remove(nodeId);
        if (node != null) {
            List<NetworkNode> nodes = nodeRegistry.get(node.getType().name());
            if (nodes != null) {
                nodes.remove(node);
            }
            log.info("Unregistered SIP node: {}", nodeId);
        }
    }

    public Optional<NetworkNode> selectNode(String nodeType) {
        List<NetworkNode> nodes = nodeRegistry.get(nodeType);
        if (nodes == null || nodes.isEmpty()) {
            log.warn("No nodes available for type: {}", nodeType);
            return Optional.empty();
        }
        List<NetworkNode> reachable = nodes.stream()
                .filter(n -> n.isReachable() && n.getStatus() == NetworkNode.NodeStatus.UP)
                .toList();
        if (reachable.isEmpty()) {
            return Optional.empty();
        }
        NetworkNode selected = selectByLeastConnections(reachable);
        return Optional.ofNullable(selected);
    }

    public Optional<NetworkNode> selectNodeByPriority(String nodeType) {
        List<NetworkNode> nodes = nodeRegistry.get(nodeType);
        if (nodes == null || nodes.isEmpty()) return Optional.empty();
        List<NetworkNode> reachable = nodes.stream()
                .filter(n -> n.isReachable() && n.getStatus() == NetworkNode.NodeStatus.UP)
                .sorted(Comparator.comparingInt(NetworkNode::getPriority)
                        .thenComparingInt(NetworkNode::getWeight))
                .toList();
        return reachable.isEmpty() ? Optional.empty() : Optional.of(reachable.get(0));
    }

    public String resolveOutboundProxy(SipMessage message) {
        Optional<NetworkNode> pcscf = selectNode("P_CSCF");
        if (pcscf.isPresent()) {
            NetworkNode node = pcscf.get();
            return "sip:" + node.getHost() + ":" + node.getPort() +
                    ";transport=" + node.getTransport().toLowerCase();
        }
        return null;
    }

    public String resolveRouteHeader(String destinationUri) {
        Optional<NetworkNode> scscf = selectNode("S_CSCF");
        if (scscf.isPresent()) {
            NetworkNode node = scscf.get();
            return "<sip:" + node.getHost() + ":" + node.getPort() +
                    ";transport=" + node.getTransport().toLowerCase() + ";lr>";
        }
        return destinationUri;
    }

    public Optional<String> resolveTargetFromE164(String phoneNumber) {
        try {
            return numberTranslationService.enumLookup(phoneNumber);
        } catch (Exception e) {
            log.warn("ENUM lookup failed for {}: {}", phoneNumber, e.getMessage());
            return Optional.of("sip:" + phoneNumber + "@" + homeDomain);
        }
    }

    public List<NetworkNode> getAllNodes() {
        return new ArrayList<>(nodeById.values());
    }

    public List<NetworkNode> getNodesByType(String type) {
        return new ArrayList<>(nodeRegistry.getOrDefault(type, Collections.emptyList()));
    }

    private NetworkNode selectByLeastConnections(List<NetworkNode> nodes) {
        NetworkNode best = nodes.get(0);
        int minLoad = best.getCurrentLoad().get();
        for (NetworkNode node : nodes) {
            int load = node.getCurrentLoad().get();
            if (load < minLoad) {
                minLoad = load;
                best = node;
            }
        }
        return best;
    }

    private NetworkNode selectWeightedRandom(List<NetworkNode> nodes) {
        int totalWeight = nodes.stream().mapToInt(NetworkNode::getWeight).sum();
        if (totalWeight <= 0) return nodes.get(0);
        int random = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (NetworkNode node : nodes) {
            cumulative += node.getWeight();
            if (random < cumulative) return node;
        }
        return nodes.get(nodes.size() - 1);
    }
}

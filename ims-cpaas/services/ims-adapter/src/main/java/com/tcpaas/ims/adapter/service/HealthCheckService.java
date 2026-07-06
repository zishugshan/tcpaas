package com.tcpaas.ims.adapter.service;

import com.tcpaas.ims.adapter.event.ImsEvent;
import com.tcpaas.ims.adapter.event.ImsEventPublisher;
import com.tcpaas.ims.adapter.model.NetworkNode;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthCheckService {

    private final SipRoutingService sipRoutingService;
    private final ImsEventPublisher eventPublisher;

    private final Map<String, NodeHealth> nodeHealthMap = new ConcurrentHashMap<>();
    private final ScheduledExecutorService healthCheckExecutor =
            Executors.newScheduledThreadPool(4, r -> {
                Thread t = new Thread(r, "health-check");
                t.setDaemon(true);
                return t;
            });

    @Value("${ims.network.discovery.interval:30000}")
    private long checkIntervalMs;

    @PostConstruct
    public void init() {
        log.info("Health check service initialized with interval: {}ms", checkIntervalMs);
    }

    @Scheduled(fixedDelayString = "${ims.network.discovery.interval:30000}")
    public void performHealthChecks() {
        List<NetworkNode> allNodes = sipRoutingService.getAllNodes();
        if (allNodes.isEmpty()) {
            log.trace("No nodes to health check");
            return;
        }

        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (NetworkNode node : allNodes) {
            futures.add(CompletableFuture.runAsync(() -> checkNode(node), healthCheckExecutor));
        }
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .orTimeout(30, TimeUnit.SECONDS)
                .whenComplete((v, e) -> {
                    if (e != null) {
                        log.warn("Health check cycle incomplete: {}", e.getMessage());
                    }
                });
    }

    private void checkNode(NetworkNode node) {
        long startTime = System.currentTimeMillis();
        boolean reachable = false;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(node.getHost(), node.getPort()), 5000);
            reachable = true;
        } catch (Exception e) {
            reachable = false;
        }
        long latency = System.currentTimeMillis() - startTime;

        NodeHealth health = nodeHealthMap.computeIfAbsent(node.getNodeId(), k -> new NodeHealth());
        health.recordCheck(reachable);

        boolean wasReachable = node.isReachable();
        node.setReachable(reachable);
        node.setLatencyMs(latency);
        node.setStatus(reachable ? NetworkNode.NodeStatus.UP : NetworkNode.NodeStatus.DOWN);
        if (reachable) {
            node.recordSuccess();
        } else {
            node.recordFailure();
        }

        if (wasReachable != reachable) {
            log.warn("Node {} status changed: reachable={} latency={}ms",
                    node.getNodeId(), reachable, latency);
            ImsEvent.EventType eventType = reachable ?
                    ImsEvent.EventType.NETWORK_NODE_UP : ImsEvent.EventType.NETWORK_NODE_DOWN;
            ImsEvent event = ImsEvent.create(eventType, ImsEvent.EventSource.HEALTH_CHECK, node.getNodeId());
            event.getPayload().put("nodeId", node.getNodeId());
            event.getPayload().put("host", node.getHost());
            event.getPayload().put("port", node.getPort());
            event.getPayload().put("latencyMs", latency);
            eventPublisher.publishSystemEvent(event);
        }
    }

    public boolean isNodeReachable(String nodeId) {
        NetworkNode node = sipRoutingService.getAllNodes().stream()
                .filter(n -> n.getNodeId().equals(nodeId))
                .findFirst()
                .orElse(null);
        return node != null && node.isReachable();
    }

    public Map<String, Object> getNodeHealth(String nodeId) {
        NetworkNode node = sipRoutingService.getAllNodes().stream()
                .filter(n -> n.getNodeId().equals(nodeId))
                .findFirst()
                .orElse(null);
        if (node == null) return Map.of("error", "Node not found");

        Map<String, Object> health = new LinkedHashMap<>();
        health.put("nodeId", node.getNodeId());
        health.put("type", node.getType().name());
        health.put("host", node.getHost());
        health.put("port", node.getPort());
        health.put("reachable", node.isReachable());
        health.put("latencyMs", node.getLatencyMs());
        health.put("status", node.getStatus().name());
        health.put("activeSessions", node.getActiveSessions());
        health.put("successRate", node.getSuccessRate());
        return health;
    }

    public Map<String, Object> getOverallHealth() {
        Map<String, Object> health = new LinkedHashMap<>();
        List<NetworkNode> allNodes = sipRoutingService.getAllNodes();
        long reachableCount = allNodes.stream().filter(NetworkNode::isReachable).count();
        health.put("totalNodes", allNodes.size());
        health.put("reachableNodes", reachableCount);
        health.put("unreachableNodes", allNodes.size() - reachableCount);
        health.put("overallHealth", reachableCount == allNodes.size() ? "HEALTHY" :
                reachableCount > 0 ? "DEGRADED" : "CRITICAL");
        return health;
    }

    private static class NodeHealth {
        private final CircularBuffer recentResults;

        NodeHealth() {
            this.recentResults = new CircularBuffer(10);
        }

        synchronized void recordCheck(boolean reachable) {
            recentResults.add(reachable);
        }

        synchronized double getSuccessRate() {
            return recentResults.getSuccessRate();
        }

        private static class CircularBuffer {
            private final boolean[] buffer;
            private int index = 0;
            private int count = 0;

            CircularBuffer(int size) {
                this.buffer = new boolean[size];
            }

            synchronized void add(boolean value) {
                buffer[index] = value;
                index = (index + 1) % buffer.length;
                if (count < buffer.length) count++;
            }

            synchronized double getSuccessRate() {
                if (count == 0) return 1.0;
                int success = 0;
                for (int i = 0; i < count; i++) {
                    if (buffer[i]) success++;
                }
                return (double) success / count;
            }
        }
    }
}

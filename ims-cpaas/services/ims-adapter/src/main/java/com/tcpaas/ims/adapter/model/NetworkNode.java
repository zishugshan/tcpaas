package com.tcpaas.ims.adapter.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NetworkNode {
    private String nodeId;
    private NodeType type;
    private String host;
    private int port;
    private String transport;
    private String diameterHost;
    private int diameterPort;
    private int weight;
    private int priority;
    private volatile NodeStatus status;
    private int activeSessions;
    private double cpuUsage;
    private double memoryUsage;
    private long latencyMs;
    private long lastSeenTimestamp;
    private long uptimeMs;
    private volatile boolean reachable;
    private final AtomicInteger currentLoad = new AtomicInteger(0);
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong failedRequests = new AtomicLong(0);

    public enum NodeType {
        P_CSCF,
        I_CSCF,
        S_CSCF,
        HSS,
        AS,
        BGCF,
        MGCF,
        MRF,
        ENUM,
        DNS,
        MEDIA_RELAY,
        DIAMETER_PROXY
    }

    public enum NodeStatus {
        UP,
        DOWN,
        DEGRADED,
        MAINTENANCE,
        UNKNOWN
    }

    public void recordSuccess() {
        totalRequests.incrementAndGet();
        lastSeenTimestamp = System.currentTimeMillis();
        reachable = true;
    }

    public void recordFailure() {
        failedRequests.incrementAndGet();
        totalRequests.incrementAndGet();
    }

    public double getSuccessRate() {
        long total = totalRequests.get();
        if (total == 0) return 1.0;
        return 1.0 - (double) failedRequests.get() / total;
    }

    public int incrementLoad() {
        return currentLoad.incrementAndGet();
    }

    public int decrementLoad() {
        return currentLoad.decrementAndGet();
    }

    public String getSipUri() {
        return "sip:" + host + ":" + port + ";transport=" + transport.toLowerCase();
    }

    public String getDiameterUri() {
        return "aaa://" + diameterHost + ":" + diameterPort;
    }
}

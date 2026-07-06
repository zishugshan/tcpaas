package com.tcpaas.ims.adapter.service;

import com.tcpaas.ims.adapter.model.NetworkNode;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class LoadBalancerService {

    @Value("${ims.network.load-balancer:least_connections}")
    private String loadBalancerStrategy;

    private LoadBalanceStrategy strategy;
    private final Map<String, AtomicInteger> roundRobinCounters = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        try {
            this.strategy = LoadBalanceStrategy.valueOf(loadBalancerStrategy.toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Unknown load balancer strategy '{}', using LEAST_CONNECTIONS", loadBalancerStrategy);
            this.strategy = LoadBalanceStrategy.LEAST_CONNECTIONS;
        }
        log.info("Load balancer initialized with strategy: {}", strategy);
    }

    public <T extends LoadBalancable> T selectNode(List<T> nodes, String nodeType) {
        if (nodes == null || nodes.isEmpty()) {
            return null;
        }
        if (nodes.size() == 1) {
            return nodes.get(0);
        }

        return switch (strategy) {
            case ROUND_ROBIN -> roundRobin(nodes, nodeType);
            case WEIGHTED -> weightedRandom(nodes);
            case RANDOM -> random(nodes);
            default -> leastConnections(nodes);
        };
    }

    public <T extends LoadBalancable> T selectNode(List<T> nodes) {
        return selectNode(nodes, "default");
    }

    public void setStrategy(String strategyName) {
        try {
            this.strategy = LoadBalanceStrategy.valueOf(strategyName.toUpperCase());
            log.info("Load balancer strategy changed to: {}", strategy);
        } catch (IllegalArgumentException e) {
            log.warn("Unknown strategy: {}", strategyName);
        }
    }

    private <T extends LoadBalancable> T roundRobin(List<T> nodes, String key) {
        AtomicInteger counter = roundRobinCounters.computeIfAbsent(key, k -> new AtomicInteger(0));
        int index = Math.abs(counter.getAndIncrement()) % nodes.size();
        return nodes.get(index);
    }

    private <T extends LoadBalancable> T leastConnections(List<T> nodes) {
        T best = nodes.get(0);
        int minLoad = best.getLoad();
        for (int i = 1; i < nodes.size(); i++) {
            int load = nodes.get(i).getLoad();
            if (load < minLoad) {
                minLoad = load;
                best = nodes.get(i);
            }
        }
        return best;
    }

    private <T extends LoadBalancable> T weightedRandom(List<T> nodes) {
        int totalWeight = nodes.stream().mapToInt(T::getWeight).sum();
        if (totalWeight <= 0) return random(nodes);
        int r = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (T node : nodes) {
            cumulative += node.getWeight();
            if (r < cumulative) return node;
        }
        return nodes.get(nodes.size() - 1);
    }

    private <T extends LoadBalancable> T random(List<T> nodes) {
        return nodes.get(ThreadLocalRandom.current().nextInt(nodes.size()));
    }

    public interface LoadBalancable {
        int getLoad();
        int getWeight();
    }

    public enum LoadBalanceStrategy {
        ROUND_ROBIN,
        LEAST_CONNECTIONS,
        WEIGHTED,
        RANDOM
    }
}

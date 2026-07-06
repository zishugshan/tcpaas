package com.tcpaas.ims.adapter.service;

import com.tcpaas.ims.adapter.model.DiameterMessage;
import com.tcpaas.ims.adapter.model.NetworkNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiameterRoutingService {

    private final Map<String, List<DiameterPeer>> peerRegistry = new ConcurrentHashMap<>();
    private final Map<String, DiameterPeer> peerById = new ConcurrentHashMap<>();

    public void registerPeer(DiameterPeer peer) {
        peerById.put(peer.getPeerId(), peer);
        peerRegistry.computeIfAbsent(peer.getRealm(), k -> new CopyOnWriteArrayList<>())
                .add(peer);
        log.info("Registered Diameter peer: {} realm={} host={}:{}",
                peer.getPeerId(), peer.getRealm(), peer.getHost(), peer.getPort());
    }

    public void unregisterPeer(String peerId) {
        DiameterPeer peer = peerById.remove(peerId);
        if (peer != null) {
            List<DiameterPeer> peers = peerRegistry.get(peer.getRealm());
            if (peers != null) {
                peers.remove(peer);
            }
        }
    }

    public Optional<DiameterPeer> selectPeer(String realm, long applicationId) {
        List<DiameterPeer> peers = peerRegistry.get(realm);
        if (peers == null || peers.isEmpty()) {
            peers = peerRegistry.values().stream()
                    .flatMap(Collection::stream)
                    .filter(p -> p.isReachable() && p.supportsApplication(applicationId))
                    .toList();
        }
        if (peers == null || peers.isEmpty()) {
            log.warn("No Diameter peers available for realm={} appId={}", realm, applicationId);
            return Optional.empty();
        }
        List<DiameterPeer> reachable = peers.stream()
                .filter(p -> p.isReachable() && p.supportsApplication(applicationId))
                .toList();
        if (reachable.isEmpty()) {
            log.warn("No reachable Diameter peers for realm={}", realm);
            return Optional.empty();
        }
        return Optional.of(selectByLeastConnections(reachable));
    }

    public String selectDestinationHost(String realm, long applicationId) {
        return selectPeer(realm, applicationId)
                .map(DiameterPeer::getHost)
                .orElse(null);
    }

    public String selectDestinationRealm(String realm) {
        if (peerRegistry.containsKey(realm)) {
            return realm;
        }
        return peerRegistry.keySet().stream().findFirst().orElse("tcpaas.ims.com");
    }

    public void updateReachability(String peerId, boolean reachable) {
        DiameterPeer peer = peerById.get(peerId);
        if (peer != null) {
            peer.setReachable(reachable);
            peer.setLastSeen(System.currentTimeMillis());
        }
    }

    private DiameterPeer selectByLeastConnections(List<DiameterPeer> peers) {
        DiameterPeer best = peers.get(0);
        for (DiameterPeer peer : peers) {
            if (peer.getActiveTransactions() < best.getActiveTransactions()) {
                best = peer;
            }
        }
        return best;
    }

    private DiameterPeer selectWeightedRandom(List<DiameterPeer> peers) {
        int totalWeight = peers.stream().mapToInt(DiameterPeer::getWeight).sum();
        if (totalWeight <= 0) return peers.get(0);
        int random = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (DiameterPeer peer : peers) {
            cumulative += peer.getWeight();
            if (random < cumulative) return peer;
        }
        return peers.get(peers.size() - 1);
    }

    public static class DiameterPeer {
        private final String peerId;
        private final String host;
        private final int port;
        private final String realm;
        private final int weight;
        private volatile boolean reachable;
        private volatile int activeTransactions;
        private volatile long lastSeen;
        private final Set<Long> supportedApplications;

        public DiameterPeer(String peerId, String host, int port, String realm, int weight) {
            this.peerId = peerId;
            this.host = host;
            this.port = port;
            this.realm = realm;
            this.weight = weight;
            this.reachable = true;
            this.activeTransactions = 0;
            this.supportedApplications = new HashSet<>();
        }

        public void addApplication(long appId) { supportedApplications.add(appId); }
        public boolean supportsApplication(long appId) {
            return supportedApplications.isEmpty() || supportedApplications.contains(appId);
        }
        public synchronized void incrementTransactions() { activeTransactions++; }
        public synchronized void decrementTransactions() { activeTransactions = Math.max(0, activeTransactions - 1); }

        public String getPeerId() { return peerId; }
        public String getHost() { return host; }
        public int getPort() { return port; }
        public String getRealm() { return realm; }
        public int getWeight() { return weight; }
        public boolean isReachable() { return reachable; }
        public void setReachable(boolean r) { this.reachable = r; }
        public int getActiveTransactions() { return activeTransactions; }
        public long getLastSeen() { return lastSeen; }
        public void setLastSeen(long t) { this.lastSeen = t; }
    }
}

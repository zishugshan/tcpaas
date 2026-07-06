package com.tcpaas.ims.adapter.diameter;

import com.tcpaas.ims.adapter.model.DiameterMessage;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.SocketChannel;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
@RequiredArgsConstructor
public class DiameterNodeManager {

    private final DiameterMessageBuilder messageBuilder;
    private final DiameterMessageParser messageParser;
    private final DiameterSessionManager sessionManager;

    private final ConcurrentHashMap<String, DiameterPeerConnection> peerConnections = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, PendingRequest> pendingRequests = new ConcurrentHashMap<>();
    private final ScheduledExecutorService watchdogExecutor =
            Executors.newScheduledThreadPool(2, r -> {
                Thread t = new Thread(r, "diameter-watchdog");
                t.setDaemon(true);
                return t;
            });
    private final ExecutorService ioExecutor =
            Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r, "diameter-io");
                t.setDaemon(true);
                return t;
            });
    private final AtomicInteger hopByHopCounter = new AtomicInteger(1);

    private Selector selector;
    private Thread selectorThread;
    private volatile boolean running;

    @PostConstruct
    public void init() throws IOException {
        this.selector = Selector.open();
        this.running = true;
        this.selectorThread = new Thread(this::selectorLoop, "diameter-selector");
        this.selectorThread.setDaemon(true);
        this.selectorThread.start();

        watchdogExecutor.scheduleAtFixedRate(this::sendWatchdog, 15, 30, TimeUnit.SECONDS);
        log.info("Diameter node manager initialized");
    }

    @PreDestroy
    public void destroy() {
        running = false;
        if (selector != null) {
            selector.wakeup();
        }
        for (DiameterPeerConnection conn : peerConnections.values()) {
            closeConnection(conn);
        }
        watchdogExecutor.shutdown();
        ioExecutor.shutdown();
        log.info("Diameter node manager destroyed");
    }

    public void connectToPeer(String peerId, String host, int port, String realm) {
        if (peerConnections.containsKey(peerId)) {
            log.warn("Already connected to peer: {}", peerId);
            return;
        }
        ioExecutor.submit(() -> {
            try {
                SocketChannel channel = SocketChannel.open();
                channel.configureBlocking(false);
                channel.connect(new InetSocketAddress(host, port));

                selector.wakeup();
                channel.register(selector, SelectionKey.OP_CONNECT, peerId);

                DiameterPeerConnection conn = new DiameterPeerConnection(peerId, host, port, realm, channel);
                peerConnections.put(peerId, conn);
                log.info("Connecting to Diameter peer {} at {}:{}", peerId, host, port);
            } catch (Exception e) {
                log.error("Failed to connect to Diameter peer {}: {}", peerId, e.getMessage());
            }
        });
    }

    public void disconnectFromPeer(String peerId) {
        DiameterPeerConnection conn = peerConnections.remove(peerId);
        if (conn != null) {
            closeConnection(conn);
            log.info("Disconnected from Diameter peer: {}", peerId);
        }
    }

    public CompletableFuture<DiameterMessage> sendRequest(DiameterMessage request, String peerId) {
        CompletableFuture<DiameterMessage> future = new CompletableFuture<>();
        DiameterPeerConnection conn = peerConnections.get(peerId);
        if (conn == null || !conn.isConnected()) {
            future.completeExceptionally(new IOException("Not connected to peer: " + peerId));
            return future;
        }

        long hopByHopId = hopByHopCounter.getAndIncrement() & 0xFFFFFFFFL;
        request.setHopByHopId(hopByHopId);
        request.setEndToEndId(DiameterMessage.generateEndToEndId());

        PendingRequest pending = new PendingRequest(hopByHopId, future, System.currentTimeMillis());
        pendingRequests.put(hopByHopId, pending);

        try {
            byte[] encoded = messageBuilder.encode(request);
            ByteBuffer buffer = ByteBuffer.wrap(encoded);
            conn.getChannel().write(buffer);
            log.debug("Sent Diameter request: cmd={} h2h={} peer={}",
                    request.getCommandCode(), hopByHopId, peerId);
        } catch (Exception e) {
            pendingRequests.remove(hopByHopId);
            future.completeExceptionally(e);
        }

        return future;
    }

    public CompletableFuture<DiameterMessage> sendRequest(DiameterMessage request, String host, int port) {
        String peerId = findOrCreatePeer(host, port);
        return sendRequest(request, peerId);
    }

    public boolean isPeerConnected(String peerId) {
        DiameterPeerConnection conn = peerConnections.get(peerId);
        return conn != null && conn.isConnected();
    }

    public List<Map<String, Object>> getPeerStatus() {
        List<Map<String, Object>> status = new ArrayList<>();
        for (DiameterPeerConnection conn : peerConnections.values()) {
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("peerId", conn.getPeerId());
            info.put("host", conn.getHost());
            info.put("port", conn.getPort());
            info.put("connected", conn.isConnected());
            info.put("realm", conn.getRealm());
            info.put("lastActivity", conn.getLastActivity());
            status.add(info);
        }
        return status;
    }

    private void selectorLoop() {
        while (running) {
            try {
                int ready = selector.select(1000);
                if (ready <= 0) continue;

                Set<SelectionKey> keys = selector.selectedKeys();
                Iterator<SelectionKey> iter = keys.iterator();

                while (iter.hasNext()) {
                    SelectionKey key = iter.next();
                    iter.remove();

                    if (!key.isValid()) continue;

                    try {
                        if (key.isConnectable()) {
                            handleConnect(key);
                        }
                        if (key.isReadable()) {
                            handleRead(key);
                        }
                    } catch (Exception e) {
                        log.error("Error handling selector key: {}", e.getMessage());
                        String peerId = (String) key.attachment();
                        if (peerId != null) {
                            DiameterPeerConnection conn = peerConnections.get(peerId);
                            if (conn != null) conn.setConnected(false);
                        }
                        key.cancel();
                    }
                }
            } catch (IOException e) {
                if (running) {
                    log.error("Selector error: {}", e.getMessage());
                }
            }
        }
    }

    private void handleConnect(SelectionKey key) throws IOException {
        SocketChannel channel = (SocketChannel) key.channel();
        String peerId = (String) key.attachment();

        if (channel.finishConnect()) {
            DiameterPeerConnection conn = peerConnections.get(peerId);
            if (conn != null) {
                conn.setConnected(true);
                conn.setLastActivity(System.currentTimeMillis());
            }
            key.interestOps(SelectionKey.OP_READ);
            log.info("Connected to Diameter peer: {}", peerId);

            DiameterMessage cer = messageBuilder.buildCer();
            byte[] encoded = messageBuilder.encode(cer);
            ByteBuffer buffer = ByteBuffer.wrap(encoded);
            channel.write(buffer);
            log.debug("Sent CER to peer: {}", peerId);

            DiameterMessage dwr = messageBuilder.buildDwr();
            byte[] dwrEncoded = messageBuilder.encode(dwr);
            ByteBuffer dwrBuf = ByteBuffer.wrap(dwrEncoded);
            channel.write(dwrBuf);
        }
    }

    private void handleRead(SelectionKey key) throws IOException {
        SocketChannel channel = (SocketChannel) key.channel();
        String peerId = (String) key.attachment();

        ByteBuffer header = ByteBuffer.allocate(20);
        int bytesRead = channel.read(header);

        if (bytesRead == -1) {
            handleDisconnect(peerId, key);
            return;
        }

        if (bytesRead < 20) return;

        header.flip();
        int versionFlags = header.get() & 0xFF;
        int msgLength = ((header.get() & 0xFF) << 16) |
                        ((header.get() & 0xFF) << 8) |
                        (header.get() & 0xFF);

        header.rewind();
        ByteBuffer fullMessage = ByteBuffer.allocate(msgLength);
        fullMessage.put(header);
        while (fullMessage.position() < msgLength) {
            int remaining = msgLength - fullMessage.position();
            int read = channel.read(fullMessage);
            if (read <= 0) break;
        }

        if (fullMessage.position() == msgLength) {
            DiameterMessage message = messageParser.parseResponse(fullMessage.array());
            if (message != null) {
                DiameterPeerConnection conn = peerConnections.get(peerId);
                if (conn != null) {
                    conn.setLastActivity(System.currentTimeMillis());
                }

                if (message.getCommandCode() == DiameterMessage.CMD_CAPABILITIES_EXCHANGE && !message.isRequest()) {
                    log.info("Received CEA from peer: {}", peerId);
                } else if (message.getCommandCode() == DiameterMessage.CMD_DEVICE_WATCHDOG) {
                    log.trace("Received DWA from peer: {}", peerId);
                } else {
                    PendingRequest pending = pendingRequests.remove(message.getHopByHopId());
                    if (pending != null) {
                        pending.getFuture().complete(message);
                    }
                    sessionManager.completeTransaction(message);
                }

                log.trace("Received Diameter message: cmd={} h2h={} from {}",
                        message.getCommandCode(), message.getHopByHopId(), peerId);
            }
        }
    }

    private void handleDisconnect(String peerId, SelectionKey key) {
        log.warn("Diameter peer disconnected: {}", peerId);
        DiameterPeerConnection conn = peerConnections.get(peerId);
        if (conn != null) {
            conn.setConnected(false);
        }
        key.cancel();
        try { key.channel().close(); } catch (IOException ignored) {}
    }

    private void sendWatchdog() {
        for (Map.Entry<String, DiameterPeerConnection> entry : peerConnections.entrySet()) {
            DiameterPeerConnection conn = entry.getValue();
            if (conn.isConnected() && conn.getChannel().isConnected()) {
                try {
                    DiameterMessage dwr = messageBuilder.buildDwr();
                    byte[] encoded = messageBuilder.encode(dwr);
                    ByteBuffer buffer = ByteBuffer.wrap(encoded);
                    conn.getChannel().write(buffer);
                    log.trace("Sent DWR to peer: {}", entry.getKey());
                } catch (Exception e) {
                    log.warn("Failed to send DWR to peer {}: {}", entry.getKey(), e.getMessage());
                    conn.setConnected(false);
                }
            }
        }

        long now = System.currentTimeMillis();
        pendingRequests.values().removeIf(p -> {
            if (now - p.getTimestamp() > 10000) {
                p.getFuture().completeExceptionally(
                        new TimeoutException("Diameter request timed out"));
                return true;
            }
            return false;
        });
    }

    private void closeConnection(DiameterPeerConnection conn) {
        try {
            conn.getChannel().close();
        } catch (IOException ignored) {}
        conn.setConnected(false);
    }

    private String findOrCreatePeer(String host, int port) {
        String peerId = "peer-" + host + "-" + port;
        if (!peerConnections.containsKey(peerId)) {
            connectToPeer(peerId, host, port, "tcpaas.ims.com");
        }
        return peerId;
    }

    private static class DiameterPeerConnection {
        private final String peerId;
        private final String host;
        private final int port;
        private final String realm;
        private final SocketChannel channel;
        private volatile boolean connected;
        private volatile long lastActivity;

        DiameterPeerConnection(String peerId, String host, int port, String realm, SocketChannel channel) {
            this.peerId = peerId;
            this.host = host;
            this.port = port;
            this.realm = realm;
            this.channel = channel;
            this.connected = false;
            this.lastActivity = System.currentTimeMillis();
        }

        public String getPeerId() { return peerId; }
        public String getHost() { return host; }
        public int getPort() { return port; }
        public String getRealm() { return realm; }
        public SocketChannel getChannel() { return channel; }
        public boolean isConnected() { return connected; }
        public void setConnected(boolean c) { this.connected = c; }
        public long getLastActivity() { return lastActivity; }
        public void setLastActivity(long t) { this.lastActivity = t; }
    }

    private static class PendingRequest {
        private final long hopByHopId;
        private final CompletableFuture<DiameterMessage> future;
        private final long timestamp;

        PendingRequest(long hopByHopId, CompletableFuture<DiameterMessage> future, long timestamp) {
            this.hopByHopId = hopByHopId;
            this.future = future;
            this.timestamp = timestamp;
        }

        public long getHopByHopId() { return hopByHopId; }
        public CompletableFuture<DiameterMessage> getFuture() { return future; }
        public long getTimestamp() { return timestamp; }
    }
}

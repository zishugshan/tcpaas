package com.tcpaas.voice.ivr;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Consumer;

@Component
@Slf4j
public class DtmfCollector {

    private final Map<String, DtmfCollection> activeCollections = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(10);

    public CompletableFuture<String> startCollection(String callId, int maxDigits, int timeoutMs, String terminator) {
        DtmfCollection existing = activeCollections.get(callId);
        if (existing != null) {
            existing.getFuture().cancel(true);
            activeCollections.remove(callId);
        }

        CompletableFuture<String> future = new CompletableFuture<>();
        StringBuilder buffer = new StringBuilder();
        ScheduledFuture<?> timeoutTask = scheduler.schedule(() -> {
            if (!future.isDone()) {
                String result = buffer.toString();
                activeCollections.remove(callId);
                log.debug("DTMF collection timed out for call {}: collected='{}'", callId, result);
                future.complete(result);
            }
        }, timeoutMs, TimeUnit.MILLISECONDS);

        DtmfCollection collection = new DtmfCollection(callId, maxDigits, timeoutMs, terminator,
                buffer, future, timeoutTask, System.currentTimeMillis());
        activeCollections.put(callId, collection);

        log.debug("DTMF collection started for call {}: maxDigits={}, timeout={}ms, terminator='{}'",
                callId, maxDigits, timeoutMs, terminator);

        return future;
    }

    public void acceptDigit(String callId, char digit) {
        DtmfCollection collection = activeCollections.get(callId);
        if (collection == null) {
            log.debug("No active DTMF collection for call {}", callId);
            return;
        }

        if (collection.getFuture().isDone()) {
            return;
        }

        String terminator = collection.getTerminator();
        if (terminator != null && terminator.indexOf(digit) >= 0) {
            String result = collection.getBuffer().toString();
            collection.getTimeoutTask().cancel(false);
            activeCollections.remove(callId);
            collection.getFuture().complete(result);
            log.debug("DTMF collection terminated for call {}: collected='{}'", callId, result);
            return;
        }

        collection.getBuffer().append(digit);
        log.debug("DTMF digit '{}' received for call {}, buffer='{}'", digit, callId, collection.getBuffer());

        if (collection.getBuffer().length() >= collection.getMaxDigits()) {
            String result = collection.getBuffer().toString();
            collection.getTimeoutTask().cancel(false);
            activeCollections.remove(callId);
            collection.getFuture().complete(result);
            log.debug("DTMF collection max digits reached for call {}: collected='{}'", callId, result);
        }
    }

    public void acceptDigits(String callId, String digits) {
        for (char c : digits.toCharArray()) {
            acceptDigit(callId, c);
        }
    }

    public void stopCollection(String callId) {
        DtmfCollection collection = activeCollections.remove(callId);
        if (collection != null) {
            collection.getTimeoutTask().cancel(false);
            if (!collection.getFuture().isDone()) {
                String result = collection.getBuffer().toString();
                collection.getFuture().complete(result);
                log.debug("DTMF collection stopped for call {}: collected='{}'", callId, result);
            }
        }
    }

    public boolean isCollecting(String callId) {
        return activeCollections.containsKey(callId);
    }

    public void setTimeoutCallback(String callId, Runnable callback) {
        DtmfCollection collection = activeCollections.get(callId);
        if (collection != null) {
            collection.getFuture().whenComplete((result, error) -> {
                if (result != null && result.isEmpty()) {
                    callback.run();
                }
            });
        }
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    private static class DtmfCollection {
        private final String callId;
        private final int maxDigits;
        private final int timeoutMs;
        private final String terminator;
        private final StringBuilder buffer;
        private final CompletableFuture<String> future;
        private final ScheduledFuture<?> timeoutTask;
        private final long startedAt;
    }
}

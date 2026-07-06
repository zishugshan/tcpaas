package com.tcpaas.ims.adapter.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.*;
import java.util.function.Supplier;

@Slf4j
@Service
public class RetryService {

    @Value("${sip.stack.retry.max-attempts:3}")
    private int maxAttempts;

    @Value("${sip.stack.retry.backoff-initial:1000}")
    private long initialBackoffMs;

    @Value("${sip.stack.retry.backoff-multiplier:2.0}")
    private double backoffMultiplier;

    @Value("${sip.stack.retry.backoff-max:10000}")
    private long maxBackoffMs;

    private final ScheduledExecutorService scheduler;

    public RetryService() {
        this.scheduler = Executors.newScheduledThreadPool(4, r -> {
            Thread t = new Thread(r, "retry-scheduler");
            t.setDaemon(true);
            return t;
        });
    }

    public <T> CompletableFuture<T> executeWithRetry(
            Supplier<CompletableFuture<T>> operation,
            String operationName) {
        return executeWithRetry(operation, operationName, maxAttempts);
    }

    public <T> CompletableFuture<T> executeWithRetry(
            Supplier<CompletableFuture<T>> operation,
            String operationName,
            int maxAttempts) {
        CompletableFuture<T> result = new CompletableFuture<>();
        retryAsync(operation, result, operationName, 1, maxAttempts, initialBackoffMs);
        return result;
    }

    private <T> void retryAsync(
            Supplier<CompletableFuture<T>> operation,
            CompletableFuture<T> resultPromise,
            String operationName,
            int attempt,
            int maxAttempts,
            long backoffMs) {
        operation.get().whenComplete((result, error) -> {
            if (error == null) {
                resultPromise.complete(result);
            } else if (attempt >= maxAttempts) {
                log.error("Operation '{}' failed after {} attempts: {}",
                        operationName, attempt, error.getMessage());
                resultPromise.completeExceptionally(error);
            } else if (isRetryable(error)) {
                long delay = Math.min(backoffMs, maxBackoffMs);
                log.warn("Operation '{}' failed (attempt {}/{}), retrying in {}ms: {}",
                        operationName, attempt, maxAttempts, delay, error.getMessage());
                scheduler.schedule(
                        () -> retryAsync(operation, resultPromise, operationName,
                                attempt + 1, maxAttempts,
                                (long) (backoffMs * backoffMultiplier)),
                        delay, TimeUnit.MILLISECONDS);
            } else {
                log.error("Operation '{}' failed with non-retryable error: {}",
                        operationName, error.getMessage());
                resultPromise.completeExceptionally(error);
            }
        });
    }

    private boolean isRetryable(Throwable error) {
        return error instanceof java.io.IOException ||
               error instanceof java.net.ConnectException ||
               error instanceof java.util.concurrent.TimeoutException ||
               error instanceof java.net.SocketTimeoutException ||
               (error instanceof RuntimeException &&
                       (error.getMessage() != null &&
                               (error.getMessage().contains("timeout") ||
                                error.getMessage().contains("reset") ||
                                error.getMessage().contains("refused") ||
                                error.getMessage().contains("retry"))));
    }
}

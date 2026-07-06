package com.imscpaas.sms.provider;

import com.tcpaas.ims.adapter.grpc.ImsAdapterGrpc;
import com.tcpaas.ims.adapter.grpc.SendSmsRequest;
import com.tcpaas.ims.adapter.grpc.SendSmsResponse;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "sms.providers.ims", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ImsSmsProvider implements SmsProvider {

    private ManagedChannel channel;
    private ImsAdapterGrpc.ImsAdapterBlockingStub blockingStub;
    private final AtomicBoolean available;

    @Value("${sms.providers.ims.host:localhost}")
    private String host;

    @Value("${sms.providers.ims.port:50051}")
    private int port;

    @Value("${sms.providers.ims.timeout:30000}")
    private int timeout;

    @Value("${sms.providers.ims.origin-host:}")
    private String originHost;

    public ImsSmsProvider() {
        this.available = new AtomicBoolean(false);
    }

    @PostConstruct
    public void init() {
        try {
            this.channel = ManagedChannelBuilder.forAddress(host, port)
                    .usePlaintext()
                    .build();
            this.blockingStub = ImsAdapterGrpc.newBlockingStub(channel)
                    .withDeadlineAfter(timeout, TimeUnit.MILLISECONDS);
            available.set(true);
            log.info("IMS SMS provider initialized: {}:{}", host, port);
        } catch (Exception e) {
            log.error("Failed to initialize IMS SMS provider: {}", e.getMessage());
            available.set(false);
        }
    }

    @Override
    public String sendMessage(String from, String to, String body, int segmentCount, String encoding) {
        if (!isAvailable()) {
            throw new RuntimeException("IMS SMS provider is not available");
        }

        try {
            SendSmsRequest request = SendSmsRequest.newBuilder()
                    .setFrom(from)
                    .setTo(to)
                    .setBody(body)
                    .setSegmentCount(segmentCount)
                    .setEncoding(encoding != null ? encoding : "GSM7")
                    .build();

            SendSmsResponse response = blockingStub.sendSms(request);

            if (response.getSuccess()) {
                log.info("IMS SMS sent: msgId={} from={} to={} status={} {}",
                        response.getMessageId(), from, to,
                        response.getStatusCode(), response.getReasonPhrase());
                return response.getMessageId();
            } else {
                log.error("IMS SMS send failed: from={} to={} status={} {} error={}",
                        from, to, response.getStatusCode(), response.getReasonPhrase(),
                        response.getErrorMessage());
                throw new RuntimeException("IMS SMS send failed: " + response.getErrorMessage());
            }
        } catch (StatusRuntimeException e) {
            log.error("IMS SMS gRPC error: {}", e.getMessage());
            available.set(false);
            throw new RuntimeException("IMS SMS gRPC error: " + e.getStatus().getDescription(), e);
        } catch (Exception e) {
            log.error("IMS SMS send failed: {}", e.getMessage());
            available.set(false);
            throw new RuntimeException("IMS SMS send failed: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isAvailable() {
        return available.get() && channel != null && !channel.isShutdown();
    }

    @Override
    public String getProviderName() {
        return "ims-" + (originHost != null && !originHost.isEmpty() ? originHost : host);
    }

    @Override
    public void healthCheck() {
        try {
            if (channel != null && !channel.isShutdown()) {
                available.set(true);
            } else {
                init();
            }
        } catch (Exception e) {
            log.warn("IMS SMS health check failed: {}", e.getMessage());
            available.set(false);
        }
    }

    @PreDestroy
    public void shutdown() {
        if (channel != null && !channel.isShutdown()) {
            try {
                channel.shutdown();
                log.info("IMS SMS provider shut down");
            } catch (Exception e) {
                log.warn("Error shutting down IMS provider: {}", e.getMessage());
            }
        }
        available.set(false);
    }
}

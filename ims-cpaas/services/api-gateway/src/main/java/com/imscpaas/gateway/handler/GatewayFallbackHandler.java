package com.imscpaas.gateway.handler;

import com.imscpaas.gateway.model.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.HandlerFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Component
public class GatewayFallbackHandler implements HandlerFunction<ServerResponse> {

    @Override
    public Mono<ServerResponse> handle(ServerRequest request) {
        String path = request.path();
        String serviceName = extractServiceName(path);

        ApiError error = ApiError.builder()
                .status(HttpStatus.SERVICE_UNAVAILABLE.value())
                .error("Service Unavailable")
                .message("The " + serviceName + " service is temporarily unavailable. Please try again later.")
                .path(path)
                .timestamp(Instant.now())
                .build();

        return ServerResponse
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(error);
    }

    private String extractServiceName(String path) {
        if (path.contains("auth")) return "Authentication";
        if (path.contains("identity")) return "Identity";
        if (path.contains("tenant")) return "Tenant";
        if (path.contains("sms")) return "SMS";
        if (path.contains("voice")) return "Voice";
        if (path.contains("ims-adapter")) return "IMS Adapter";
        if (path.contains("sip")) return "SIP Gateway";
        if (path.contains("diameter")) return "Diameter Gateway";
        if (path.contains("cdr")) return "CDR";
        if (path.contains("billing")) return "Billing";
        if (path.contains("usage")) return "Usage";
        if (path.contains("number")) return "Number";
        if (path.contains("email")) return "Email";
        if (path.contains("push")) return "Push Notification";
        if (path.contains("video")) return "Video";
        if (path.contains("chat")) return "Chat";
        if (path.contains("notification")) return "Notification";
        if (path.contains("webhook")) return "Webhook";
        if (path.contains("analytics")) return "Analytics";
        if (path.contains("log")) return "Logging";
        if (path.contains("audit")) return "Audit";
        if (path.contains("provisioning")) return "Provisioning";
        if (path.contains("storage")) return "Storage";
        if (path.contains("admin")) return "Admin";
        if (path.contains("developer")) return "Developer Portal";
        return "Unknown";
    }
}

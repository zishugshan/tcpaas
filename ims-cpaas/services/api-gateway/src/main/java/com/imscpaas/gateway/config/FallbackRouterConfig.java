package com.imscpaas.gateway.config;

import com.imscpaas.gateway.handler.GatewayFallbackHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class FallbackRouterConfig {

    @Bean
    public RouterFunction<ServerResponse> fallbackRoutes(GatewayFallbackHandler fallbackHandler) {
        return RouterFunctions.route()
                .path("/fallback", builder -> builder
                        .GET("/auth", fallbackHandler)
                        .GET("/identity", fallbackHandler)
                        .GET("/tenant", fallbackHandler)
                        .GET("/sms", fallbackHandler)
                        .GET("/voice", fallbackHandler)
                        .GET("/ims-adapter", fallbackHandler)
                        .GET("/sip", fallbackHandler)
                        .GET("/diameter", fallbackHandler)
                        .GET("/cdr", fallbackHandler)
                        .GET("/billing", fallbackHandler)
                        .GET("/usage", fallbackHandler)
                        .GET("/numbers", fallbackHandler)
                        .GET("/email", fallbackHandler)
                        .GET("/push", fallbackHandler)
                        .GET("/video", fallbackHandler)
                        .GET("/chat", fallbackHandler)
                        .GET("/notifications", fallbackHandler)
                        .GET("/webhooks", fallbackHandler)
                        .GET("/analytics", fallbackHandler)
                        .GET("/logs", fallbackHandler)
                        .GET("/audit", fallbackHandler)
                        .GET("/provisioning", fallbackHandler)
                        .GET("/storage", fallbackHandler)
                        .GET("/admin", fallbackHandler)
                        .GET("/developer", fallbackHandler)
                        .GET("/**", fallbackHandler)
                )
                .build();
    }
}

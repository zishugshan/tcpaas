package com.tcpaas.voice.config;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class GrpcClientConfig {

    @Value("${ims-adapter.grpc.host:localhost}")
    private String grpcHost;

    @Value("${ims-adapter.grpc.port:50051}")
    private int grpcPort;

    @Bean(name = "imsAdapterChannel")
    public ManagedChannel imsAdapterChannel() {
        return ManagedChannelBuilder.forAddress(grpcHost, grpcPort)
                .usePlaintext()
                .keepAliveTime(30, TimeUnit.SECONDS)
                .keepAliveTimeout(10, TimeUnit.SECONDS)
                .keepAliveWithoutCalls(true)
                .maxInboundMessageSize(16 * 1024 * 1024)
                .enableRetry()
                .build();
    }
}

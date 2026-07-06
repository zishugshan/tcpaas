package com.tcpaas.ims.adapter.config;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Slf4j
@Configuration
public class GrpcConfig {

    @Value("${grpc.server.port:50051}")
    private int grpcPort;

    @Value("${grpc.server.max-inbound-message-size:16777216}")
    private int maxInboundMessageSize;

    @Value("${grpc.server.keepalive-time:60}")
    private long keepaliveTime;

    @Value("${grpc.server.keepalive-timeout:20}")
    private long keepaliveTimeout;

    @Bean(destroyMethod = "shutdown")
    public Server grpcServer(
            io.grpc.BindableService imsAdapterGrpcService) throws Exception {
        Server server = ServerBuilder.forPort(grpcPort)
                .addService(imsAdapterGrpcService)
                .addService(ProtoReflectionService.newInstance())
                .maxInboundMessageSize(maxInboundMessageSize)
                .keepAliveTime(keepaliveTime, TimeUnit.SECONDS)
                .keepAliveTimeout(keepaliveTimeout, TimeUnit.SECONDS)
                .permitKeepAliveWithoutCalls(true)
                .build();
        server.start();
        log.info("gRPC server started on port {}", grpcPort);
        return server;
    }
}

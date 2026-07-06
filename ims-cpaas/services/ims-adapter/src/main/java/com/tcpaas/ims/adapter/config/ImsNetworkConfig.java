package com.tcpaas.ims.adapter.config;

import com.tcpaas.ims.adapter.model.NetworkNode;
import com.tcpaas.ims.adapter.service.SipRoutingService;
import jakarta.annotation.PostConstruct;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Setter
@Configuration
@ConfigurationProperties(prefix = "ims.network")
public class ImsNetworkConfig {

    private List<NodeProperties> nodes = new ArrayList<>();

    private final SipRoutingService sipRoutingService;

    public ImsNetworkConfig(SipRoutingService sipRoutingService) {
        this.sipRoutingService = sipRoutingService;
    }

    @PostConstruct
    public void registerNodes() {
        for (NodeProperties np : nodes) {
            try {
                NetworkNode node = NetworkNode.builder()
                        .nodeId(np.id)
                        .type(NetworkNode.NodeType.valueOf(np.type))
                        .host(np.host)
                        .port(np.port)
                        .transport(np.transport != null ? np.transport : "UDP")
                        .diameterHost(np.diameterHost != null ? np.diameterHost : np.host)
                        .diameterPort(np.diameterPort > 0 ? np.diameterPort : 3868)
                        .weight(np.weight > 0 ? np.weight : 10)
                        .priority(np.priority > 0 ? np.priority : 1)
                        .status(NetworkNode.NodeStatus.UP)
                        .reachable(true)
                        .build();
                sipRoutingService.registerNode(node);
            } catch (Exception e) {
                log.error("Failed to register network node '{}': {}", np.id, e.getMessage());
            }
        }
        log.info("Registered {} IMS network nodes from configuration", nodes.size());
    }

    @Setter
    public static class NodeProperties {
        private String id;
        private String type;
        private String host;
        private int port;
        private String transport;
        private String diameterHost;
        private int diameterPort;
        private int weight;
        private int priority;
    }
}

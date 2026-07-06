package com.imscpaas.number.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic numberOrdersTopic() {
        return new NewTopic("number-orders", 3, (short) 1);
    }

    @Bean
    public NewTopic numberPortsTopic() {
        return new NewTopic("number-ports", 3, (short) 1);
    }

    @Bean
    public NewTopic numberProvisioningTopic() {
        return new NewTopic("number-provisioning", 3, (short) 1);
    }
}

package com.cloudstock.order.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.web.client.RestClient;

@Configuration
public class AppConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public NewTopic orderConfirmedTopic() {
        return TopicBuilder.name("cloudstock.order.confirmed").partitions(1).replicas(1).build();
    }
}

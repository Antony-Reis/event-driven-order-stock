package com.antony.stock.infra.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String EVENT_PRODUCTS = "products";
    public static final String EVENT_STOCK = "stock";

    @Bean
    public NewTopic eventProducts(){
        return TopicBuilder.name(EVENT_PRODUCTS)
                .partitions(2)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic eventStock(){
        return TopicBuilder.name(EVENT_STOCK)
                .partitions(2)
                .replicas(1)
                .build();
    }
}

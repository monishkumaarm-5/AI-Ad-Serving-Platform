package com.adplatform.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.impressions}")
    private String impressionsTopic;

    @Value("${app.kafka.topics.clicks}")
    private String clicksTopic;

    @Bean
    public NewTopic impressionsTopic() {
        return TopicBuilder.name(impressionsTopic).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic clicksTopic() {
        return TopicBuilder.name(clicksTopic).partitions(3).replicas(1).build();
    }
}

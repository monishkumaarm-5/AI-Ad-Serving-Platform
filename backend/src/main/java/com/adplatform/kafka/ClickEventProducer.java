package com.adplatform.kafka;

import com.adplatform.kafka.event.ClickEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClickEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.clicks}")
    private String topic;

    public void publish(ClickEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.campaignId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish click event for campaign {}: {}", event.campaignId(), ex.getMessage());
                    }
                });
    }
}

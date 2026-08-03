package com.adplatform.kafka;

import com.adplatform.kafka.event.ImpressionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/** Publishes impression events onto Kafka for the click-stream/analytics consumer. Async, non-blocking. */
@Service
@RequiredArgsConstructor
@Slf4j
public class ImpressionEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.impressions}")
    private String topic;

    public void publish(ImpressionEvent event) {
        kafkaTemplate.send(topic, String.valueOf(event.campaignId()), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish impression event for campaign {}: {}", event.campaignId(), ex.getMessage());
                    }
                });
    }
}

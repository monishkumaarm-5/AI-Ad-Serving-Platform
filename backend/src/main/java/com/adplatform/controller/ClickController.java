package com.adplatform.controller;

import com.adplatform.dto.AdServeDtos.ClickRequest;
import com.adplatform.entity.Campaign;
import com.adplatform.entity.Click;
import com.adplatform.kafka.ClickEventProducer;
import com.adplatform.kafka.event.ClickEvent;
import com.adplatform.repository.ClickRepository;
import com.adplatform.service.CampaignService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** POST /api/click - stores timestamp, device, user, campaign; publishes to Kafka for async aggregation. */
@RestController
@RequiredArgsConstructor
public class ClickController {

    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH");

    private final ClickRepository clickRepository;
    private final ClickEventProducer clickEventProducer;
    private final CampaignService campaignService;

    @PostMapping("/api/click")
    public ResponseEntity<Void> click(@RequestBody ClickRequest request) {
        String hourBucket = LocalDateTime.now().format(HOUR_FORMAT);

        clickRepository.save(Click.builder()
                .campaignId(request.campaignId())
                .userRef(request.userRef())
                .device(request.device())
                .country(request.country())
                .city(request.city())
                .hourBucket(hourBucket)
                .build());

        Campaign campaign = campaignService.findEntity(request.campaignId());

        clickEventProducer.publish(new ClickEvent(
                request.campaignId(), request.userRef(), request.device(),
                request.country(), request.city(), hourBucket, campaign.getCpc().doubleValue()
        ));

        return ResponseEntity.accepted().build();
    }
}

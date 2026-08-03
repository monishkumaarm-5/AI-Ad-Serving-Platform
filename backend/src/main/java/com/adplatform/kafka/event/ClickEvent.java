package com.adplatform.kafka.event;

public record ClickEvent(
        Long campaignId,
        String userRef,
        String device,
        String country,
        String city,
        String hourBucket,
        double cpc
) {}

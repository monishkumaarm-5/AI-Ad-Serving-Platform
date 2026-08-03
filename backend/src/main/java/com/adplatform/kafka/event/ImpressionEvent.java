package com.adplatform.kafka.event;

public record ImpressionEvent(
        String impressionId,
        Long campaignId,
        String userRef,
        String device,
        String country,
        String city,
        String language,
        String hourBucket,
        double cpm
) {}

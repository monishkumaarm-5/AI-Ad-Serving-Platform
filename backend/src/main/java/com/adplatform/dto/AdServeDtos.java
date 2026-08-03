package com.adplatform.dto;

public class AdServeDtos {

    public record ServeAdResponse(
            Long campaignId,
            String name,
            String mediaUrl,
            String mediaType,
            double score,
            String impressionId
    ) {}

    public record ClickRequest(
            Long campaignId,
            String userRef,
            String device,
            String country,
            String city
    ) {}
}

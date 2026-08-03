package com.adplatform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public class CampaignDtos {

    public record CreateCampaignRequest(
            @NotBlank String name,
            @NotNull @Positive BigDecimal totalBudget,
            @NotNull @Positive BigDecimal cpm,
            BigDecimal cpc,
            String contentCategory,
            TargetingDto targeting
    ) {}

    public record TargetingDto(
            String locations,
            Integer minAge,
            Integer maxAge,
            String languages,
            String devices,
            String interests
    ) {}

    public record CampaignResponse(
            Long id,
            Long advertiserId,
            String name,
            String mediaUrl,
            String mediaType,
            BigDecimal totalBudget,
            BigDecimal remainingBudget,
            BigDecimal cpm,
            BigDecimal cpc,
            String contentCategory,
            String status,
            TargetingDto targeting
    ) {}
}

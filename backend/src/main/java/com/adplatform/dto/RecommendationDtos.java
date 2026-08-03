package com.adplatform.dto;

import java.util.List;

public class RecommendationDtos {

    public record AdCandidateDto(Long campaignId, String contentCategory, String interests, double bidCpm) {}

    public record RecommendationRequest(
            String contentCategory,
            List<String> userInterests,
            List<String> watchHistory,
            List<AdCandidateDto> candidates
    ) {}

    public record RecommendationResponse(
            Long bestCampaignId,
            List<ScoredCandidate> ranked,
            String reasoning
    ) {}

    public record ScoredCandidate(Long campaignId, double score) {}
}

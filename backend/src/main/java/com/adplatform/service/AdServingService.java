package com.adplatform.service;

import com.adplatform.datastructures.AdRanker;
import com.adplatform.datastructures.AdRanker.Candidate;
import com.adplatform.datastructures.LRUCache;
import com.adplatform.datastructures.SlidingWindowRateLimiter;
import com.adplatform.dto.AdServeDtos.ServeAdResponse;
import com.adplatform.dto.RecommendationDtos.AdCandidateDto;
import com.adplatform.dto.RecommendationDtos.RecommendationRequest;
import com.adplatform.dto.RecommendationDtos.RecommendationResponse;
import com.adplatform.entity.Campaign;
import com.adplatform.entity.Impression;
import com.adplatform.kafka.ImpressionEventProducer;
import com.adplatform.kafka.event.ImpressionEvent;
import com.adplatform.repository.ImpressionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implements the GET /serve-ad pipeline described in the spec:
 * location -> age -> language -> device -> current time -> budget remaining
 * -> best matching ad. Combines a fast in-memory LRU cache, a sliding-window
 * rate limiter, hard targeting filters, the PriorityQueue-based AdRanker,
 * and an optional call-out to the Gemini/LangGraph recommendation service
 * for interest/watch-history based re-ranking.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdServingService {

    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH");

    private final CampaignService campaignService;
    private final TargetingService targetingService;
    private final BudgetEngineService budgetEngineService;
    private final RecommendationClient recommendationClient;
    private final ImpressionEventProducer impressionEventProducer;
    private final ImpressionRepository impressionRepository;
    private final AdRanker adRanker = new AdRanker();

    // Signature -> winning campaignId, short-lived cache to skip re-ranking for identical repeat requests.
    private final LRUCache<String, Long> decisionCache = new LRUCache<>(2000);

    // Per-client-key sliding-window rate limiter: 20 requests / second.
    private final SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter(20, 1000);

    public record ServeAdRequest(String clientKey, String location, Integer age, String language,
                                  String device, String contentCategory, List<String> userInterests,
                                  List<String> watchHistory) {}

    public Optional<ServeAdResponse> serveAd(ServeAdRequest req) {
        if (!rateLimiter.allow(req.clientKey() == null ? "anonymous" : req.clientKey())) {
            log.warn("Rate limit exceeded for client {}", req.clientKey());
            return Optional.empty();
        }

        String cacheKey = String.join("|", nz(req.location()), String.valueOf(req.age()),
                nz(req.language()), nz(req.device()), nz(req.contentCategory()));

        List<Campaign> active = campaignService.findActiveCampaigns();

        List<Campaign> eligible = active.stream()
                .filter(c -> targetingService.isEligible(c, req.location(), req.age(), req.language(), req.device()))
                .filter(c -> c.getRemainingBudget().doubleValue() > 0)
                .collect(Collectors.toList());

        if (eligible.isEmpty()) {
            return Optional.empty();
        }

        Set<String> userInterestSet = req.userInterests() == null ? Set.of() : Set.copyOf(req.userInterests());

        List<Candidate> candidates = eligible.stream()
                .map(c -> new Candidate(
                        c.getId(),
                        c.getCpm().doubleValue(),
                        estimatedCtr(c),
                        targetingService.isEligible(c, req.location(), req.age(), req.language(), req.device()) ? 1.0 : 0.0,
                        targetingService.interestMatchScore(c, req.contentCategory(), userInterestSet)
                ))
                .toList();

        Candidate winner = adRanker.best(candidates);
        if (winner == null) return Optional.empty();

        // Optional AI re-rank: ask the recommendation service to pick among the
        // top-5 deterministic candidates using content category + interests + watch history.
        List<Candidate> top5 = adRanker.topK(candidates, 5);
        RecommendationResponse aiResponse = tryAiRerank(req, eligible, top5);
        if (aiResponse != null && aiResponse.bestCampaignId() != null) {
            winner = top5.stream()
                    .filter(c -> c.campaignId().equals(aiResponse.bestCampaignId()))
                    .findFirst()
                    .orElse(winner);
        }

        Campaign chosen = eligible.stream().filter(c -> c.getId().equals(winner.campaignId())).findFirst().orElseThrow();
        decisionCache.put(cacheKey, chosen.getId());

        boolean stillActive = budgetEngineService.recordImpressionAndCheckBudget(chosen.getId(), chosen.getCpm());
        if (!stillActive) {
            log.info("Campaign {} exhausted budget on this impression", chosen.getId());
        }

        String impressionId = UUID.randomUUID().toString();
        String hourBucket = LocalDateTime.now().format(HOUR_FORMAT);

        // Persist impression (also mirrored via Kafka to the click-stream/analytics pipeline).
        impressionRepository.save(Impression.builder()
                .campaignId(chosen.getId())
                .userRef(req.clientKey())
                .device(req.device())
                .country(req.location())
                .city(null)
                .language(req.language())
                .hourBucket(hourBucket)
                .build());

        impressionEventProducer.publish(new ImpressionEvent(
                impressionId, chosen.getId(), req.clientKey(), req.device(), req.location(), null,
                req.language(), hourBucket, chosen.getCpm().doubleValue()
        ));

        return Optional.of(new ServeAdResponse(
                chosen.getId(), chosen.getName(), chosen.getMediaUrl(), chosen.getMediaType(),
                winner.compositeScore(), impressionId
        ));
    }

    private RecommendationResponse tryAiRerank(ServeAdRequest req, List<Campaign> eligible, List<Candidate> top5) {
        List<AdCandidateDto> candidateDtos = top5.stream()
                .map(c -> {
                    Campaign camp = eligible.stream().filter(e -> e.getId().equals(c.campaignId())).findFirst().orElse(null);
                    String interests = camp != null && !camp.getTargetingRules().isEmpty()
                            ? camp.getTargetingRules().get(0).getInterests() : null;
                    return new AdCandidateDto(c.campaignId(), camp != null ? camp.getContentCategory() : null,
                            interests, c.bidCpm());
                })
                .toList();

        RecommendationRequest request = new RecommendationRequest(
                req.contentCategory(), req.userInterests(), req.watchHistory(), candidateDtos
        );
        return recommendationClient.recommend(request);
    }

    /** Placeholder CTR estimate; in production this would come from a trained model / historical stats. */
    private double estimatedCtr(Campaign campaign) {
        return 0.02; // 2% baseline CTR
    }

    private String nz(String s) {
        return s == null ? "" : s;
    }
}

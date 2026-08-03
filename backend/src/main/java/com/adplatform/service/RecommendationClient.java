package com.adplatform.service;

import com.adplatform.dto.RecommendationDtos.RecommendationRequest;
import com.adplatform.dto.RecommendationDtos.RecommendationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Talks to the Python LangGraph + Gemini recommendation microservice.
 * Ad serving must never hang or fail because the AI service is slow/down,
 * so every call has a short timeout and falls back to `null` (meaning:
 * "use the deterministic AdRanker score only") on any error.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationClient {

    private final WebClient recommendationWebClient;

    public RecommendationResponse recommend(RecommendationRequest request) {
        try {
            return recommendationWebClient.post()
                    .uri("/recommend")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(RecommendationResponse.class)
                    .timeout(Duration.ofMillis(400))
                    .onErrorResume(e -> {
                        log.warn("Recommendation service unavailable, falling back to heuristic ranking: {}", e.getMessage());
                        return Mono.empty();
                    })
                    .block();
        } catch (Exception e) {
            log.warn("Recommendation call failed: {}", e.getMessage());
            return null;
        }
    }
}

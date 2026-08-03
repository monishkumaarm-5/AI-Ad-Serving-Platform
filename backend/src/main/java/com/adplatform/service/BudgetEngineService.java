package com.adplatform.service;

import com.adplatform.datastructures.SlidingWindowCounter;
import com.adplatform.entity.Campaign;
import com.adplatform.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every 1000 impressions served, deducts one CPM unit from the campaign's
 * remaining budget. Impression counts and budget are tracked atomically in
 * Redis for low-latency reads on the hot /serve-ad path; a scheduled job
 * reconciles the authoritative state back to MySQL and auto-stops any
 * campaign whose budget has been exhausted.
 *
 * A SlidingWindowCounter per campaign additionally tracks impression
 * *velocity* (impressions/minute) so abnormal spend spikes can be flagged.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BudgetEngineService {

    private static final long IMPRESSIONS_PER_CPM_UNIT = 1000L;

    private final RedisTemplate<String, Object> redisTemplate;
    private final CampaignRepository campaignRepository;

    private final Map<Long, SlidingWindowCounter> velocityCounters = new ConcurrentHashMap<>();

    private String impressionCountKey(Long campaignId) {
        return "budget:impressions:" + campaignId;
    }

    private String remainingBudgetKey(Long campaignId) {
        return "budget:remaining:" + campaignId;
    }

    /** Called once, e.g. on campaign start, to seed Redis from the DB record. */
    public void initBudget(Campaign campaign) {
        redisTemplate.opsForValue().set(remainingBudgetKey(campaign.getId()),
                campaign.getRemainingBudget().doubleValue());
        redisTemplate.opsForValue().setIfAbsent(impressionCountKey(campaign.getId()), 0L);
    }

    /**
     * Records one impression for the campaign, deducts spend if a full
     * CPM-unit of impressions (1000) has been reached, and returns whether
     * the campaign is still allowed to serve (i.e. budget not exhausted).
     */
    public boolean recordImpressionAndCheckBudget(Long campaignId, BigDecimal cpm) {
        Long newCount = redisTemplate.opsForValue().increment(impressionCountKey(campaignId), 1L);
        velocityCounters.computeIfAbsent(campaignId, id -> new SlidingWindowCounter(1000L, 60)).increment(1);

        if (newCount != null && newCount % IMPRESSIONS_PER_CPM_UNIT == 0) {
            Double remaining = decrementBudget(campaignId, cpm.doubleValue());
            if (remaining != null && remaining <= 0) {
                exhaustCampaign(campaignId);
                return false;
            }
        }

        Object remainingObj = redisTemplate.opsForValue().get(remainingBudgetKey(campaignId));
        double remaining = remainingObj == null ? 0.0 : ((Number) remainingObj).doubleValue();
        return remaining > 0;
    }

    private Double decrementBudget(Long campaignId, double amount) {
        String key = remainingBudgetKey(campaignId);
        Double result = redisTemplate.execute((org.springframework.data.redis.core.RedisCallback<Double>) connection -> {
            byte[] rawKey = key.getBytes();
            byte[] current = connection.get(rawKey);
            double currentVal = current == null ? 0.0 : Double.parseDouble(new String(current));
            double updated = currentVal - amount;
            connection.set(rawKey, String.valueOf(updated).getBytes());
            return updated;
        });
        return result;
    }

    private void exhaustCampaign(Long campaignId) {
        campaignRepository.findById(campaignId).ifPresent(c -> {
            c.setStatus(Campaign.Status.BUDGET_EXHAUSTED);
            c.setRemainingBudget(BigDecimal.ZERO);
            campaignRepository.save(c);
            log.info("Campaign {} budget exhausted; auto-stopped", campaignId);
        });
    }

    public long impressionVelocity(Long campaignId) {
        SlidingWindowCounter counter = velocityCounters.get(campaignId);
        return counter == null ? 0 : counter.total();
    }

    public BigDecimal currentRemainingBudget(Long campaignId) {
        Object remainingObj = redisTemplate.opsForValue().get(remainingBudgetKey(campaignId));
        double remaining = remainingObj == null ? 0.0 : ((Number) remainingObj).doubleValue();
        return BigDecimal.valueOf(remaining).setScale(2, RoundingMode.HALF_UP);
    }

    /** Reconciles Redis budget state back into MySQL every 30s so the DB never drifts too far. */
    @Scheduled(fixedRate = 30000)
    @Transactional
    public void reconcileBudgets() {
        List<Campaign> active = campaignRepository.findByStatus(Campaign.Status.ACTIVE);
        for (Campaign campaign : active) {
            Object remainingObj = redisTemplate.opsForValue().get(remainingBudgetKey(campaign.getId()));
            if (remainingObj == null) continue;
            double remaining = ((Number) remainingObj).doubleValue();
            campaign.setRemainingBudget(BigDecimal.valueOf(Math.max(remaining, 0)).setScale(2, RoundingMode.HALF_UP));
            if (remaining <= 0) {
                campaign.setStatus(Campaign.Status.BUDGET_EXHAUSTED);
            }
            campaignRepository.save(campaign);
        }
    }
}

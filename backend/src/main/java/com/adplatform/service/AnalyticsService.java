package com.adplatform.service;

import com.adplatform.dto.AnalyticsDtos.CampaignAnalyticsResponse;
import com.adplatform.dto.AnalyticsDtos.DevicePoint;
import com.adplatform.dto.AnalyticsDtos.GeoPoint;
import com.adplatform.dto.AnalyticsDtos.HourlyPoint;
import com.adplatform.entity.Campaign;
import com.adplatform.repository.CampaignRepository;
import com.adplatform.repository.ClickRepository;
import com.adplatform.repository.DeviceStatRepository;
import com.adplatform.repository.GeoStatRepository;
import com.adplatform.repository.HourlyStatRepository;
import com.adplatform.repository.ImpressionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final CampaignRepository campaignRepository;
    private final ImpressionRepository impressionRepository;
    private final ClickRepository clickRepository;
    private final HourlyStatRepository hourlyStatRepository;
    private final DeviceStatRepository deviceStatRepository;
    private final GeoStatRepository geoStatRepository;

    public CampaignAnalyticsResponse getCampaignAnalytics(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Campaign not found: " + campaignId));

        long impressions = impressionRepository.countByCampaignId(campaignId);
        long clicks = clickRepository.countByCampaignId(campaignId);
        double ctr = impressions == 0 ? 0.0 : (double) clicks / impressions * 100.0;

        BigDecimal revenueSpent = campaign.getTotalBudget().subtract(campaign.getRemainingBudget())
                .setScale(2, RoundingMode.HALF_UP);

        var hourly = hourlyStatRepository.findByCampaignIdOrderByHourBucketAsc(campaignId).stream()
                .map(h -> new HourlyPoint(h.getHourBucket(), h.getImpressions(), h.getClicks(), h.getRevenue()))
                .toList();

        var devices = deviceStatRepository.findByCampaignIdOrderByImpressionsDesc(campaignId).stream()
                .map(d -> new DevicePoint(d.getDevice(), d.getImpressions(), d.getClicks()))
                .toList();

        var geo = geoStatRepository.findByCampaignIdOrderByImpressionsDesc(campaignId).stream()
                .map(g -> new GeoPoint(g.getCountry(), g.getCity(), g.getImpressions(), g.getClicks()))
                .toList();

        return new CampaignAnalyticsResponse(
                campaignId, impressions, clicks, Math.round(ctr * 100.0) / 100.0,
                revenueSpent, campaign.getRemainingBudget(), hourly, devices, geo
        );
    }
}

package com.adplatform.controller;

import com.adplatform.dto.AnalyticsDtos.CampaignAnalyticsResponse;
import com.adplatform.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/api/analytics/campaign/{id}")
    public CampaignAnalyticsResponse campaignAnalytics(@PathVariable Long id) {
        return analyticsService.getCampaignAnalytics(id);
    }
}

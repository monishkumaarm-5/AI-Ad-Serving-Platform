package com.adplatform.dto;

import java.math.BigDecimal;
import java.util.List;

public class AnalyticsDtos {

    public record CampaignAnalyticsResponse(
            Long campaignId,
            long totalImpressions,
            long totalClicks,
            double ctr,
            BigDecimal revenueSpent,
            BigDecimal budgetRemaining,
            List<HourlyPoint> hourly,
            List<DevicePoint> topDevices,
            List<GeoPoint> topGeo
    ) {}

    public record HourlyPoint(String hour, long impressions, long clicks, BigDecimal revenue) {}

    public record DevicePoint(String device, long impressions, long clicks) {}

    public record GeoPoint(String country, String city, long impressions, long clicks) {}
}

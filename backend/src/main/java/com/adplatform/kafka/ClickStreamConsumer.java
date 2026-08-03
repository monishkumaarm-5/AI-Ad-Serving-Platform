package com.adplatform.kafka;

import com.adplatform.entity.Click;
import com.adplatform.entity.DeviceStat;
import com.adplatform.entity.GeoStat;
import com.adplatform.entity.HourlyStat;
import com.adplatform.kafka.event.ClickEvent;
import com.adplatform.kafka.event.ImpressionEvent;
import com.adplatform.repository.ClickRepository;
import com.adplatform.repository.DeviceStatRepository;
import com.adplatform.repository.GeoStatRepository;
import com.adplatform.repository.HourlyStatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The "Click Stream Processor -> Analytics Service -> MySQL" leg of the
 * architecture diagram. Consumes impression/click events off Kafka
 * asynchronously (decoupling the hot /serve-ad and /click request paths from
 * write-heavy aggregation) and upserts rolling hourly/device/geo stat rows
 * that the dashboard reads from.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ClickStreamConsumer {

    private final HourlyStatRepository hourlyStatRepository;
    private final DeviceStatRepository deviceStatRepository;
    private final GeoStatRepository geoStatRepository;
    private final ClickRepository clickRepository;

    @KafkaListener(topics = "${app.kafka.topics.impressions}", groupId = "ad-serving-analytics")
    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 500))
    @Transactional
    public void onImpression(ImpressionEvent event) {
        try {
            upsertHourly(event.campaignId(), event.hourBucket(), 1, 0, BigDecimal.ZERO);
            upsertDevice(event.campaignId(), event.device(), 1, 0);
            upsertGeo(event.campaignId(), event.country(), event.city(), 1, 0);
        } catch (Exception e) {
            log.error("Error processing impression event {}: {}", event.impressionId(), e.getMessage());
            throw e; // triggers @Retryable
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.clicks}", groupId = "ad-serving-analytics")
    @Retryable(maxAttempts = 3, backoff = @Backoff(delay = 500))
    @Transactional
    public void onClick(ClickEvent event) {
        try {
            clickRepository.save(Click.builder()
                    .campaignId(event.campaignId())
                    .userRef(event.userRef())
                    .device(event.device())
                    .country(event.country())
                    .city(event.city())
                    .hourBucket(event.hourBucket())
                    .build());

            BigDecimal revenue = BigDecimal.valueOf(event.cpc()).setScale(2, RoundingMode.HALF_UP);
            upsertHourly(event.campaignId(), event.hourBucket(), 0, 1, revenue);
            upsertDevice(event.campaignId(), event.device(), 0, 1);
            upsertGeo(event.campaignId(), event.country(), event.city(), 0, 1);
        } catch (Exception e) {
            log.error("Error processing click event for campaign {}: {}", event.campaignId(), e.getMessage());
            throw e;
        }
    }

    private void upsertHourly(Long campaignId, String hourBucket, long impressions, long clicks, BigDecimal revenue) {
        if (hourBucket == null) return;
        HourlyStat stat = hourlyStatRepository.findByCampaignIdAndHourBucket(campaignId, hourBucket)
                .orElseGet(() -> HourlyStat.builder().campaignId(campaignId).hourBucket(hourBucket).build());
        stat.setImpressions(stat.getImpressions() + impressions);
        stat.setClicks(stat.getClicks() + clicks);
        stat.setRevenue(stat.getRevenue().add(revenue));
        hourlyStatRepository.save(stat);
    }

    private void upsertDevice(Long campaignId, String device, long impressions, long clicks) {
        String d = device == null ? "unknown" : device;
        DeviceStat stat = deviceStatRepository.findByCampaignIdAndDevice(campaignId, d)
                .orElseGet(() -> DeviceStat.builder().campaignId(campaignId).device(d).build());
        stat.setImpressions(stat.getImpressions() + impressions);
        stat.setClicks(stat.getClicks() + clicks);
        deviceStatRepository.save(stat);
    }

    private void upsertGeo(Long campaignId, String country, String city, long impressions, long clicks) {
        String c = country == null ? "unknown" : country;
        String ci = city == null ? "unknown" : city;
        GeoStat stat = geoStatRepository.findByCampaignIdAndCountryAndCity(campaignId, c, ci)
                .orElseGet(() -> GeoStat.builder().campaignId(campaignId).country(c).city(ci).build());
        stat.setImpressions(stat.getImpressions() + impressions);
        stat.setClicks(stat.getClicks() + clicks);
        geoStatRepository.save(stat);
    }
}

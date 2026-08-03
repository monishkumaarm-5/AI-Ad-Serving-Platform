package com.adplatform.repository;

import com.adplatform.entity.HourlyStat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HourlyStatRepository extends JpaRepository<HourlyStat, Long> {
    Optional<HourlyStat> findByCampaignIdAndHourBucket(Long campaignId, String hourBucket);
    List<HourlyStat> findByCampaignIdOrderByHourBucketAsc(Long campaignId);
}

package com.adplatform.repository;

import com.adplatform.entity.DeviceStat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceStatRepository extends JpaRepository<DeviceStat, Long> {
    Optional<DeviceStat> findByCampaignIdAndDevice(Long campaignId, String device);
    List<DeviceStat> findByCampaignIdOrderByImpressionsDesc(Long campaignId);
}

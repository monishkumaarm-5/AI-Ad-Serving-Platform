package com.adplatform.repository;

import com.adplatform.entity.GeoStat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GeoStatRepository extends JpaRepository<GeoStat, Long> {
    Optional<GeoStat> findByCampaignIdAndCountryAndCity(Long campaignId, String country, String city);
    List<GeoStat> findByCampaignIdOrderByImpressionsDesc(Long campaignId);
}

package com.adplatform.repository;

import com.adplatform.entity.Impression;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ImpressionRepository extends JpaRepository<Impression, Long> {
    long countByCampaignId(Long campaignId);
    List<Impression> findByCampaignId(Long campaignId);
}

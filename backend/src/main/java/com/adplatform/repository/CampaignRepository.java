package com.adplatform.repository;

import com.adplatform.entity.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    List<Campaign> findByAdvertiserId(Long advertiserId);
    List<Campaign> findByStatus(Campaign.Status status);
}

package com.adplatform.repository;

import com.adplatform.entity.Click;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClickRepository extends JpaRepository<Click, Long> {
    long countByCampaignId(Long campaignId);
}

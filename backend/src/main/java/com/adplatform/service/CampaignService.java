package com.adplatform.service;

import com.adplatform.dto.CampaignDtos.CreateCampaignRequest;
import com.adplatform.dto.CampaignDtos.CampaignResponse;
import com.adplatform.dto.CampaignDtos.TargetingDto;
import com.adplatform.entity.Campaign;
import com.adplatform.entity.TargetingRule;
import com.adplatform.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class CampaignService {

    private final CampaignRepository campaignRepository;

    @Transactional
    public CampaignResponse createCampaign(Long advertiserId, CreateCampaignRequest request) {
        Campaign campaign = Campaign.builder()
                .advertiserId(advertiserId)
                .name(request.name())
                .totalBudget(request.totalBudget())
                .remainingBudget(request.totalBudget())
                .cpm(request.cpm())
                .cpc(request.cpc() == null ? java.math.BigDecimal.ZERO : request.cpc())
                .contentCategory(request.contentCategory())
                .status(Campaign.Status.DRAFT)
                .build();

        if (request.targeting() != null) {
            TargetingDto t = request.targeting();
            TargetingRule rule = TargetingRule.builder()
                    .campaign(campaign)
                    .locations(t.locations())
                    .minAge(t.minAge() == null ? 0 : t.minAge())
                    .maxAge(t.maxAge() == null ? 120 : t.maxAge())
                    .languages(t.languages())
                    .devices(t.devices())
                    .interests(t.interests())
                    .build();
            campaign.getTargetingRules().add(rule);
        }

        Campaign saved = campaignRepository.save(campaign);
        return toResponse(saved);
    }

    public List<CampaignResponse> listForAdvertiser(Long advertiserId) {
        return campaignRepository.findByAdvertiserId(advertiserId).stream().map(this::toResponse).toList();
    }

    public CampaignResponse get(Long campaignId) {
        return toResponse(findEntity(campaignId));
    }

    public Campaign findEntity(Long campaignId) {
        return campaignRepository.findById(campaignId)
                .orElseThrow(() -> new NoSuchElementException("Campaign not found: " + campaignId));
    }

    @Transactional
    public CampaignResponse updateMedia(Long campaignId, String mediaUrl, String mediaType) {
        Campaign campaign = findEntity(campaignId);
        campaign.setMediaUrl(mediaUrl);
        campaign.setMediaType(mediaType);
        return toResponse(campaignRepository.save(campaign));
    }

    @Transactional
    public CampaignResponse start(Long campaignId) {
        Campaign campaign = findEntity(campaignId);
        if (campaign.getRemainingBudget().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            campaign.setStatus(Campaign.Status.BUDGET_EXHAUSTED);
        } else {
            campaign.setStatus(Campaign.Status.ACTIVE);
        }
        return toResponse(campaignRepository.save(campaign));
    }

    @Transactional
    public CampaignResponse stop(Long campaignId) {
        Campaign campaign = findEntity(campaignId);
        campaign.setStatus(Campaign.Status.STOPPED);
        return toResponse(campaignRepository.save(campaign));
    }

    public List<Campaign> findActiveCampaigns() {
        return campaignRepository.findByStatus(Campaign.Status.ACTIVE);
    }

    public CampaignResponse toResponse(Campaign c) {
        TargetingDto targetingDto = null;
        if (!c.getTargetingRules().isEmpty()) {
            TargetingRule t = c.getTargetingRules().get(0);
            targetingDto = new TargetingDto(t.getLocations(), t.getMinAge(), t.getMaxAge(),
                    t.getLanguages(), t.getDevices(), t.getInterests());
        }
        return new CampaignResponse(
                c.getId(), c.getAdvertiserId(), c.getName(), c.getMediaUrl(), c.getMediaType(),
                c.getTotalBudget(), c.getRemainingBudget(), c.getCpm(), c.getCpc(),
                c.getContentCategory(), c.getStatus().name(), targetingDto
        );
    }
}

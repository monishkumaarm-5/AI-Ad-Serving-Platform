package com.adplatform.controller;

import com.adplatform.dto.CampaignDtos.CampaignResponse;
import com.adplatform.dto.CampaignDtos.CreateCampaignRequest;
import com.adplatform.entity.Campaign;
import com.adplatform.security.CurrentUserProvider;
import com.adplatform.service.BudgetEngineService;
import com.adplatform.service.CampaignService;
import com.adplatform.service.MediaStorageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/campaigns")
@RequiredArgsConstructor
public class CampaignController {

    private final CampaignService campaignService;
    private final MediaStorageService mediaStorageService;
    private final BudgetEngineService budgetEngineService;
    private final CurrentUserProvider currentUserProvider;

    @PostMapping
    public ResponseEntity<CampaignResponse> create(@Valid @RequestBody CreateCampaignRequest request) {
        Long advertiserId = currentUserProvider.currentUserId();
        return ResponseEntity.ok(campaignService.createCampaign(advertiserId, request));
    }

    @GetMapping
    public ResponseEntity<List<CampaignResponse>> list() {
        Long advertiserId = currentUserProvider.currentUserId();
        return ResponseEntity.ok(campaignService.listForAdvertiser(advertiserId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CampaignResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(campaignService.get(id));
    }

    @PostMapping("/{id}/media")
    public ResponseEntity<CampaignResponse> uploadMedia(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        String url = mediaStorageService.store(file);
        String type = mediaStorageService.detectMediaType(file);
        return ResponseEntity.ok(campaignService.updateMedia(id, url, type));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<CampaignResponse> start(@PathVariable Long id) {
        Campaign entity = campaignService.findEntity(id);
        budgetEngineService.initBudget(entity);
        return ResponseEntity.ok(campaignService.start(id));
    }

    @PostMapping("/{id}/stop")
    public ResponseEntity<CampaignResponse> stop(@PathVariable Long id) {
        return ResponseEntity.ok(campaignService.stop(id));
    }
}

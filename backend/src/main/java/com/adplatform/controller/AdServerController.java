package com.adplatform.controller;

import com.adplatform.dto.AdServeDtos.ServeAdResponse;
import com.adplatform.service.AdServingService;
import com.adplatform.service.AdServingService.ServeAdRequest;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * GET /api/serve-ad implements the pipeline from the spec:
 * location -> age -> language -> device -> current time -> budget remaining -> best matching ad.
 * Public endpoint (no auth) since it's called by the video player on behalf of end users.
 */
@RestController
@RequiredArgsConstructor
public class AdServerController {

    private final AdServingService adServingService;

    @GetMapping("/api/serve-ad")
    public ResponseEntity<ServeAdResponse> serveAd(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer age,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String device,
            @RequestParam(required = false) String contentCategory,
            @RequestParam(required = false) List<String> interests,
            @RequestParam(required = false) List<String> watchHistory,
            HttpServletRequest httpRequest
    ) {
        String clientKey = userId != null ? userId : httpRequest.getRemoteAddr();

        ServeAdRequest request = new ServeAdRequest(
                clientKey, location, age, language, device, contentCategory, interests, watchHistory
        );

        return adServingService.serveAd(request)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}

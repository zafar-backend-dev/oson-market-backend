package uz.osonmarket.analytics.controller.admin;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.analytics.admin.AnalyticsAdminAdvertisementAttributionService;
import uz.osonmarket.analytics.dto.request.AnalyticsAdvertisementAttributionRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAdvertisementAttributionPage;

@RestController
@RequestMapping("/api/admin/analytics/advertisements")
public class AnalyticsAdminAdvertisementAttributionController {

    private final AnalyticsAdminAdvertisementAttributionService service;

    public AnalyticsAdminAdvertisementAttributionController(
            AnalyticsAdminAdvertisementAttributionService service) {
        this.service = service;
    }

    @PostMapping("/attribution/report")
    public ResponseEntity<AnalyticsAdvertisementAttributionPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsAdvertisementAttributionRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
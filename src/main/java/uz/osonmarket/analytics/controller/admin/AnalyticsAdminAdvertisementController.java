package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminAdvertisementService;
import uz.osonmarket.analytics.dto.request.AnalyticsAdvertisementReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAdvertisementReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminAdvertisementController {

    private final AnalyticsAdminAdvertisementService service;

    public AnalyticsAdminAdvertisementController(
            AnalyticsAdminAdvertisementService service) {
        this.service = service;
    }

    @PostMapping("/advertisements/report")
    public ResponseEntity<AnalyticsAdvertisementReportPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsAdvertisementReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
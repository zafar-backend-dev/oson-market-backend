package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminProfileService;
import uz.osonmarket.analytics.dto.request.AnalyticsProfileReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsProfileReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminProfileController {

    private final AnalyticsAdminProfileService service;

    public AnalyticsAdminProfileController(
            AnalyticsAdminProfileService service) {
        this.service = service;
    }

    @PostMapping("/profile/report")
    public ResponseEntity<AnalyticsProfileReportPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsProfileReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
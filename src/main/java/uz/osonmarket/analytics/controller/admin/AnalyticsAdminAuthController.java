package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminAuthService;
import uz.osonmarket.analytics.dto.request.AnalyticsAuthReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAuthReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminAuthController {

    private final AnalyticsAdminAuthService service;

    public AnalyticsAdminAuthController(
            AnalyticsAdminAuthService service) {
        this.service = service;
    }

    @PostMapping("/auth/report")
    public ResponseEntity<AnalyticsAuthReportPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsAuthReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
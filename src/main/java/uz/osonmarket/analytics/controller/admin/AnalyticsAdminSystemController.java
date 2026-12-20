package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminSystemService;
import uz.osonmarket.analytics.dto.request.AnalyticsSystemReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsSystemReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminSystemController {

    private final AnalyticsAdminSystemService service;

    public AnalyticsAdminSystemController(
            AnalyticsAdminSystemService service) {
        this.service = service;
    }

    @PostMapping("/system/report")
    public ResponseEntity<AnalyticsSystemReportPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsSystemReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
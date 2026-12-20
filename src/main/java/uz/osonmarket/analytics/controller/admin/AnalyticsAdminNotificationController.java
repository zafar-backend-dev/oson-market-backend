package uz.osonmarket.analytics.controller.admin;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.analytics.admin.AnalyticsAdminNotificationService;
import uz.osonmarket.analytics.dto.request.AnalyticsNotificationReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsNotificationReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminNotificationController {

    private final AnalyticsAdminNotificationService service;

    public AnalyticsAdminNotificationController(
            AnalyticsAdminNotificationService service) {
        this.service = service;
    }

    @PostMapping("/notifications/report")
    public ResponseEntity<AnalyticsNotificationReportPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsNotificationReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
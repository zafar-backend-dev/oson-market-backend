package uz.osonmarket.analytics.controller.admin;

import java.util.List;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminPlatformService;
import uz.osonmarket.analytics.dto.request.AnalyticsPlatformReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsPlatformStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSessionStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsScreenStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsPlatformReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminPlatformController {

    private final AnalyticsAdminPlatformService service;

    public AnalyticsAdminPlatformController(
            AnalyticsAdminPlatformService service) {

        this.service = service;
    }

    @PostMapping("/platforms/report")
    public ResponseEntity<List<AnalyticsPlatformStatisticsResponse>> platforms(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsPlatformReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.platforms(jwt, request));
    }

    @PostMapping("/sessions/report")
    public ResponseEntity<AnalyticsPlatformReportPage<AnalyticsSessionStatisticsResponse>> sessions(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsPlatformReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.sessions(jwt, request));
    }

    @PostMapping("/screens/report")
    public ResponseEntity<AnalyticsPlatformReportPage<AnalyticsScreenStatisticsResponse>> screens(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsPlatformReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.screens(jwt, request));
    }
}
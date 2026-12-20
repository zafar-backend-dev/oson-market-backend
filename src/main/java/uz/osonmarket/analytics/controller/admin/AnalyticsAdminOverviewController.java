package uz.osonmarket.analytics.controller.admin;

import java.time.Instant;
import java.util.List;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminOverviewService;
import uz.osonmarket.analytics.dto.response.AnalyticsOverviewResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsEventCountResponse;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminOverviewController {

    private final AnalyticsAdminOverviewService service;

    public AnalyticsAdminOverviewController(
            AnalyticsAdminOverviewService service) {

        this.service = service;
    }

    @GetMapping("/overview")
    public ResponseEntity<AnalyticsOverviewResponse> overview(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("from") Instant from,
            @RequestParam("to") Instant to) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.overview(jwt, from, to));
    }

    @GetMapping("/event-counts")
    public ResponseEntity<List<AnalyticsEventCountResponse>> eventCounts(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("from") Instant from,
            @RequestParam("to") Instant to) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.eventCounts(jwt, from, to));
    }
}
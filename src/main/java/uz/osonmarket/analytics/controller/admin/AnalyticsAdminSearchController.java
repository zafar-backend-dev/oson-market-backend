package uz.osonmarket.analytics.controller.admin;

import java.util.UUID;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminSearchService;
import uz.osonmarket.analytics.dto.request.AnalyticsSearchReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchHistoryResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchKeywordStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchProductClickResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchReportPage;

@RestController
@RequestMapping("/api/admin/analytics/search")
public class AnalyticsAdminSearchController {

    private final AnalyticsAdminSearchService service;

    public AnalyticsAdminSearchController(
            AnalyticsAdminSearchService service) {

        this.service = service;
    }

    @PostMapping("/overview")
    public ResponseEntity<AnalyticsSearchStatisticsResponse> overview(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsSearchReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.overview(jwt, request));
    }

    @PostMapping("/history")
    public ResponseEntity<AnalyticsSearchReportPage<AnalyticsSearchHistoryResponse>> history(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsSearchReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.history(jwt, request));
    }

    @PostMapping("/keywords")
    public ResponseEntity<AnalyticsSearchReportPage<AnalyticsSearchKeywordStatisticsResponse>> keywords(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsSearchReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.keywords(jwt, request));
    }

    @PostMapping("/{searchId}/clicks")
    public ResponseEntity<AnalyticsSearchReportPage<AnalyticsSearchProductClickResponse>> clicks(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("searchId") UUID searchId,
            @RequestBody AnalyticsSearchReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.clicks(jwt, request, searchId));
    }
}
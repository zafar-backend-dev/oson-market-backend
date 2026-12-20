package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminCommerceService;
import uz.osonmarket.analytics.dto.request.AnalyticsCommerceReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsCommerceOverviewResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsCommerceProductPage;

@RestController
@RequestMapping("/api/admin/analytics/commerce")
public class AnalyticsAdminCommerceController {

    private final AnalyticsAdminCommerceService service;

    public AnalyticsAdminCommerceController(
            AnalyticsAdminCommerceService service) {

        this.service = service;
    }

    @PostMapping("/overview")
    public ResponseEntity<AnalyticsCommerceOverviewResponse> overview(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsCommerceReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.overview(jwt, request));
    }

    @PostMapping("/products")
    public ResponseEntity<AnalyticsCommerceProductPage> products(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsCommerceReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.products(jwt, request));
    }
}
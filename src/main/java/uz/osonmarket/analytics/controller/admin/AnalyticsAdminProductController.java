package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminProductService;
import uz.osonmarket.analytics.dto.request.AnalyticsProductReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsProductReportPage;
import uz.osonmarket.analytics.dto.response.AnalyticsImageReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminProductController {

    private final AnalyticsAdminProductService service;

    public AnalyticsAdminProductController(
            AnalyticsAdminProductService service) {

        this.service = service;
    }

    @PostMapping("/products/report")
    public ResponseEntity<AnalyticsProductReportPage> products(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsProductReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.products(jwt, request));
    }

    @PostMapping("/images/report")
    public ResponseEntity<AnalyticsImageReportPage> images(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsProductReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.images(jwt, request));
    }
}
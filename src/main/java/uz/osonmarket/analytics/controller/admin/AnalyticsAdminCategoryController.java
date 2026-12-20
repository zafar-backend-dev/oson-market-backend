package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminCategoryService;
import uz.osonmarket.analytics.dto.request.AnalyticsCategoryReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsCategoryReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminCategoryController {

    private final AnalyticsAdminCategoryService service;

    public AnalyticsAdminCategoryController(
            AnalyticsAdminCategoryService service) {

        this.service = service;
    }

    @PostMapping("/categories/report")
    public ResponseEntity<AnalyticsCategoryReportPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsCategoryReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
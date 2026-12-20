package uz.osonmarket.analytics.controller.admin;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminChatService;
import uz.osonmarket.analytics.dto.request.AnalyticsChatReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsChatReportPage;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminChatController {

    private final AnalyticsAdminChatService service;

    public AnalyticsAdminChatController(
            AnalyticsAdminChatService service) {
        this.service = service;
    }

    @PostMapping("/chat/report")
    public ResponseEntity<AnalyticsChatReportPage> report(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsChatReportRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.report(jwt, request));
    }
}
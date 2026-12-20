package uz.osonmarket.analytics.controller.admin;

import java.util.UUID;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminTimelineService;
import uz.osonmarket.analytics.dto.request.AnalyticsTimelineRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsTimelinePageResponse;

@RestController
@RequestMapping("/api/admin/analytics/subjects")
public class AnalyticsAdminTimelineController {

    private final AnalyticsAdminTimelineService service;

    public AnalyticsAdminTimelineController(
            AnalyticsAdminTimelineService service) {

        this.service = service;
    }

    @PostMapping("/{subjectId}/timeline")
    public ResponseEntity<AnalyticsTimelinePageResponse> timeline(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("subjectId") UUID subjectId,
            @RequestBody AnalyticsTimelineRequest request) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.find(jwt, subjectId, request));
    }
}
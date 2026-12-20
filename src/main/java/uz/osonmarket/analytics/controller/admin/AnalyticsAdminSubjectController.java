package uz.osonmarket.analytics.controller.admin;

import java.util.UUID;
import java.time.Instant;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import uz.osonmarket.analytics.admin.AnalyticsAdminSubjectService;
import uz.osonmarket.analytics.dto.response.AnalyticsSubjectPageResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSubjectProfileResponse;

@RestController
@RequestMapping("/api/admin/analytics")
public class AnalyticsAdminSubjectController {

    private final AnalyticsAdminSubjectService service;

    public AnalyticsAdminSubjectController(
            AnalyticsAdminSubjectService service) {

        this.service = service;
    }

    @GetMapping("/subjects")
    public ResponseEntity<AnalyticsSubjectPageResponse> subjects(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.list(jwt, page, size));
    }

    @GetMapping("/subjects/{subjectId}")
    public ResponseEntity<AnalyticsSubjectProfileResponse> profile(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("subjectId") UUID subjectId,
            @RequestParam("from") Instant from,
            @RequestParam("to") Instant to) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.profile(jwt, subjectId, from, to));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<AnalyticsSubjectProfileResponse> profileByUser(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("userId") UUID userId,
            @RequestParam("from") Instant from,
            @RequestParam("to") Instant to) {

        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(service.profileByUser(jwt, userId, from, to));
    }
}
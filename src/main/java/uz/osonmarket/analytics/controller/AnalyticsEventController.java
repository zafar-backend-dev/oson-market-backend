package uz.osonmarket.analytics.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.analytics.identity.AnalyticsIdentityService;
import uz.osonmarket.analytics.tracking.AnalyticsEventIngestionService;
import uz.osonmarket.analytics.dto.request.AnalyticsBatchRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsBatchResponse;

@RestController
@RequestMapping("/api/analytics/events")
public class AnalyticsEventController {

    private final AnalyticsIdentityService identity;
    private final AnalyticsEventIngestionService ingestion;

    public AnalyticsEventController(
            AnalyticsIdentityService identity,
            AnalyticsEventIngestionService ingestion) {

        this.identity = identity;
        this.ingestion = ingestion;
    }

    @PostMapping
    public ResponseEntity<AnalyticsBatchResponse> ingest(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsBatchRequest request) {

        var subject = identity.resolve(jwt);

        var response = ingestion.ingest(
                subject.id(),
                request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}
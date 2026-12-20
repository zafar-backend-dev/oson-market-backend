package uz.osonmarket.analytics.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.analytics.identity.AnalyticsIdentityService;
import uz.osonmarket.analytics.consent.AnalyticsConsentService;
import uz.osonmarket.analytics.dto.request.AnalyticsConsentRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsConsentResponse;

@RestController
@RequestMapping("/api/analytics/consent")
public class AnalyticsConsentController {

    private final AnalyticsIdentityService identity;
    private final AnalyticsConsentService consent;

    public AnalyticsConsentController(
            AnalyticsIdentityService identity,
            AnalyticsConsentService consent) {

        this.identity = identity;
        this.consent = consent;
    }

    @GetMapping
    public ResponseEntity<AnalyticsConsentResponse> get(
            @AuthenticationPrincipal Jwt jwt) {

        var subject = identity.resolve(jwt);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(consent.get(subject.id()));
    }

    @PutMapping
    public ResponseEntity<AnalyticsConsentResponse> update(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsConsentRequest request) {

        var subject = identity.resolve(jwt);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(consent.update(subject.id(), request));
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal Jwt jwt) {

        var subject = identity.resolve(jwt);

        consent.revokeAndDelete(subject.id());

        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .build();
    }
}
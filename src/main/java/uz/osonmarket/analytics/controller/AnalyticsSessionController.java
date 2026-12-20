package uz.osonmarket.analytics.controller;

import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.analytics.identity.AnalyticsIdentityService;
import uz.osonmarket.analytics.session.AnalyticsSessionService;
import uz.osonmarket.analytics.dto.request.AnalyticsSessionRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsSessionResponse;

import uz.osonmarket.analytics.dto.request.AnalyticsSessionDurationRequest;

@RestController
@RequestMapping("/api/analytics/sessions")
public class AnalyticsSessionController {

    private final AnalyticsIdentityService identity;
    private final AnalyticsSessionService sessions;

    public AnalyticsSessionController(
            AnalyticsIdentityService identity,
            AnalyticsSessionService sessions) {

        this.identity = identity;
        this.sessions = sessions;
    }

    private UUID requireAuthSessionId(Jwt jwt) {

        if (jwt == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED);
        }

        Object claim = jwt.getClaims().get("sid");

        if (!(claim instanceof String value)
                || value.length() != 36) {

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "ANALYTICS_AUTH_SESSION_REQUIRED");
        }

        try {
            UUID id = UUID.fromString(value);

            if (!id.toString().equalsIgnoreCase(value)) {
                throw new IllegalArgumentException();
            }

            return id;

        } catch (IllegalArgumentException exception) {

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "ANALYTICS_AUTH_SESSION_INVALID");
        }
    }

    @PostMapping
    public ResponseEntity<AnalyticsSessionResponse> start(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody AnalyticsSessionRequest request) {

        var subject = identity.resolve(jwt);

        var response = sessions.start(
                subject.id(),
                requireAuthSessionId(jwt),
                request);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @PutMapping("/{sessionId}/duration")
    public ResponseEntity<Void> saveDuration(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId,
            @RequestBody AnalyticsSessionDurationRequest request) {

        var subject = identity.resolve(jwt);

        sessions.saveDurations(
                sessionId,
                subject.id(),
                request);

        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .build();
    }

    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Void> close(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId) {

        var subject = identity.resolve(jwt);

        sessions.close(
                sessionId,
                subject.id());

        return ResponseEntity.noContent()
                .cacheControl(CacheControl.noStore())
                .build();
    }
}
package uz.osonmarket.analytics.session;

import java.util.UUID;
import uz.osonmarket.analytics.security.AnalyticsAuthSessionResolver;
import uz.osonmarket.analytics.dto.request.AnalyticsSessionDurationRequest;
import uz.osonmarket.analytics.security.AnalyticsRateLimiter;
import uz.osonmarket.analytics.enums.AnalyticsRateScope;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import uz.osonmarket.analytics.dto.request.AnalyticsSessionRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsSessionResponse;
import uz.osonmarket.analytics.repository.AnalyticsSessionRepository;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Service
public class AnalyticsSessionService {

    private final AnalyticsSessionRepository sessions;
    private final AnalyticsRateLimiter rateLimiter;
    private final AnalyticsSessionPolicy policy;

    public AnalyticsSessionService(
            AnalyticsSessionRepository sessions,
            AnalyticsRateLimiter rateLimiter,
            AnalyticsSessionPolicy policy) {

        this.sessions = sessions;
        this.rateLimiter = rateLimiter;
        this.policy = policy;
    }

    @Transactional
    public AnalyticsSessionResponse start(
            UUID subjectId,
            UUID authSessionId,
            AnalyticsSessionRequest request) {

        if (authSessionId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "ANALYTICS_AUTH_SESSION_REQUIRED");
        }

        if (subjectId == null
                || request == null
                || request.channel() == null
                || request.language() == null) {

            throw new AnalyticsValidationException(
                    "INVALID_ANALYTICS_SESSION");
        }

        requireLiveAuthSession(subjectId, authSessionId);
        requireConsent(subjectId);

        rateLimiter.requireAllowed(
                subjectId,
                AnalyticsRateScope.SESSION_START);

        var session = sessions.create(
                subjectId,
                authSessionId,
                request.channel(),
                request.language());

        return new AnalyticsSessionResponse(
                session.id(),
                session.startedAt());
    }

    @Transactional
    public AnalyticsSession requireActive(
            UUID sessionId,
            UUID subjectId) {

        requireLiveAuthSession(
                subjectId,
                AnalyticsAuthSessionResolver.requireCurrent());

        requireConsent(subjectId);
        requireAuthSessionOwnership(sessionId, subjectId);

        var session = sessions.findOwned(
                sessionId, subjectId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND));

        policy.requireActive(session);

        return session;
    }

    @Transactional
    public void touch(
            UUID sessionId,
            UUID subjectId) {

        requireActive(sessionId, subjectId);

        if (!sessions.touch(sessionId, subjectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public void close(
            UUID sessionId,
            UUID subjectId) {

        requireLiveAuthSession(
                subjectId,
                AnalyticsAuthSessionResolver.requireCurrent());

        requireAuthSessionOwnership(sessionId, subjectId);

        sessions.findOwned(sessionId, subjectId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND));

        sessions.close(sessionId, subjectId);
    }

    @Transactional
    public void saveDurations(
            UUID sessionId,
            UUID subjectId,
            AnalyticsSessionDurationRequest request) {

        if (sessionId == null
                || subjectId == null
                || request == null) {

            throw new AnalyticsValidationException(
                    "INVALID_ANALYTICS_SESSION_DURATION");
        }

        long active = validateDuration(
                request.activeDurationMs());

        long idle = validateDuration(
                request.idleDurationMs());

        long background = validateDuration(
                request.backgroundDurationMs());

        long unknown = validateDuration(
                request.unknownDurationMs());

        try {
            Math.addExact(
                Math.addExact(active, idle),
                Math.addExact(background, unknown)
            );
        } catch (ArithmeticException exception) {
            throw new AnalyticsValidationException(
                    "INVALID_ANALYTICS_SESSION_DURATION");
        }

        requireActive(sessionId, subjectId);

        if (!sessions.saveDurations(
                sessionId,
                subjectId,
                active,
                idle,
                background,
                unknown)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "ANALYTICS_DURATION_REJECTED");
        }
    }

    private long validateDuration(Long value) {

        if (value == null || value < 0) {
            throw new AnalyticsValidationException(
                    "INVALID_ANALYTICS_SESSION_DURATION");
        }

        return value;
    }

    private void requireLiveAuthSession(
            UUID subjectId,
            UUID authSessionId) {

        UUID currentAuthSessionId =
                AnalyticsAuthSessionResolver.requireCurrent();

        if (!currentAuthSessionId.equals(authSessionId)
                || !sessions.lockActiveAuthSession(
                        subjectId,
                        authSessionId)) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "ANALYTICS_AUTH_SESSION_EXPIRED");
        }
    }

    private void requireAuthSessionOwnership(
            UUID sessionId,
            UUID subjectId) {

        UUID authSessionId =
                AnalyticsAuthSessionResolver.requireCurrent();

        if (!sessions.lockAuthSessionOwnership(
                sessionId,
                subjectId,
                authSessionId)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND);
        }
    }

    private void requireConsent(UUID subjectId) {

        if (!sessions.lockAllowedConsent(subjectId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "ANALYTICS_CONSENT_REQUIRED");
        }
    }
}
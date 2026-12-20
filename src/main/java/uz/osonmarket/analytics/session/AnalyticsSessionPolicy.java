package uz.osonmarket.analytics.session;

import java.time.Instant;
import java.time.Duration;

import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.config.AnalyticsLimits;
import uz.osonmarket.analytics.exception.AnalyticsSessionExpiredException;

@Component
public class AnalyticsSessionPolicy {

    private final AnalyticsLimits limits;

    public AnalyticsSessionPolicy(AnalyticsLimits limits) {
        this.limits = limits;
    }

    public boolean isActive(AnalyticsSession session) {

        if (session == null || session.endedAt() != null) {
            return false;
        }

        Instant cutoff = Instant.now().minus(
            Duration.ofMinutes(limits.inactivityMinutes())
        );

        return session.lastActivityAt().isAfter(cutoff);
    }

    public void requireActive(AnalyticsSession session) {

        if (session.endedAt() != null) {
            throw new AnalyticsSessionExpiredException();
        }

        Instant cutoff = Instant.now().minus(
            Duration.ofMinutes(
                limits.inactivityMinutes()
            )
        );

        if (!session.lastActivityAt().isAfter(cutoff)) {
            throw new AnalyticsSessionExpiredException();
        }
    }
}
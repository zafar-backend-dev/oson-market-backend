package uz.osonmarket.analytics.validation;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import uz.osonmarket.advertising.admin.AdvertisementAnalyticsEligibility;
import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;
import uz.osonmarket.analytics.exception.AnalyticsValidationException;

@Component
public class AnalyticsAdvertisementValidator {

    private final JdbcTemplate jdbc;
    private final AdvertisementAnalyticsEligibility eligibility;
    private final boolean enabled;

    public AnalyticsAdvertisementValidator(
            JdbcTemplate jdbc,
            AdvertisementAnalyticsEligibility eligibility,
            @Value("${app.analytics.advertisement-events.enabled:false}")
            boolean enabled) {

        this.jdbc = jdbc;
        this.eligibility = eligibility;
        this.enabled = enabled;
    }

    private record SessionContext(
            UUID userId,
            String channel,
            String language) {}

    public void validate(
            UUID subjectId,
            UUID sessionId,
            List<AnalyticsEventRequest> events) {

        var advertisements = events.stream()
            .filter(event ->
                event.eventType().startsWith(
                    "ADVERTISEMENT_"))
            .toList();

        if (advertisements.isEmpty()) {
            return;
        }

        if (!enabled) {
            throw new AnalyticsValidationException(
                "ADVERTISEMENT_ANALYTICS_NOT_READY");
        }

        var contexts = jdbc.query("""
            SELECT
                u.user_id,
                s.channel,
                s.language
            FROM public.analytics_sessions s
            JOIN public.analytics_subjects u
                ON u.id = s.subject_id
            JOIN public.analytics_consents c
                ON c.subject_id = u.id
            WHERE s.id = ?
              AND s.subject_id = ?
              AND s.ended_at IS NULL
              AND u.user_id IS NOT NULL
              AND c.analytics_allowed = TRUE
            """,
            (rs, row) -> new SessionContext(
                rs.getObject("user_id", UUID.class),
                rs.getString("channel"),
                rs.getString("language")
            ),
            sessionId,
            subjectId
        );

        if (contexts.size() != 1) {
            throw new AnalyticsValidationException(
                "INVALID_ADVERTISEMENT_ANALYTICS_SESSION");
        }

        var context = contexts.get(0);

        if (!"WEB".equals(context.channel())
                && !"APP".equals(context.channel())) {

            throw new AnalyticsValidationException(
                "INVALID_ADVERTISEMENT_ANALYTICS_CHANNEL");
        }

        for (var event : advertisements) {

            boolean allowed = eligibility.allows(
                context.userId(),
                event.advertisementId(),
                context.channel(),
                context.language(),
                event.advertisementPlacement(),
                event.eventType(),
                event.occurredAt()
            );

            if (!allowed) {
                throw new AnalyticsValidationException(
                    "ADVERTISEMENT_EVENT_NOT_ELIGIBLE");
            }
        }
    }
}
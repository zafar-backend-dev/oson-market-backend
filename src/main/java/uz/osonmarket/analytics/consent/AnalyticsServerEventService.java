package uz.osonmarket.analytics.consent;

import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;

@Service
public class AnalyticsServerEventService {

    private final JdbcTemplate jdbc;
    private final AnalyticsServerEventRepository events;
    private final boolean enabled;

    @Value("${app.analytics.server-events.activation-at:}")
    private String activationAt;

    public AnalyticsServerEventService(
            JdbcTemplate jdbc,
            AnalyticsServerEventRepository events,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.jdbc = jdbc;
        this.events = events;
        this.enabled = enabled;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean record(
            UUID userId,
            EventType eventType,
            UUID entityId,
            Instant occurredAt,
            boolean reviewerTest) {

        return record(userId, eventType, entityId,
                occurredAt, reviewerTest, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean record(
            UUID userId,
            EventType eventType,
            UUID entityId,
            Instant occurredAt,
            boolean reviewerTest,
            UUID productId) {

        if (productId != null
                && eventType != EventType.CHAT_MESSAGE_SENT) {
            return false;
        }

        if (!enabled
                || reviewerTest
                || userId == null
                || eventType == null
                || entityId == null
                || occurredAt == null) {
            return false;
        }

        if (activationAt == null || activationAt.isBlank()) {
            return false;
        }

        final Instant activationBoundary;

        try {
            activationBoundary = Instant.parse(
                activationAt.trim());
        } catch (java.time.format.DateTimeParseException ex) {
            return false;
        }

        if (occurredAt.isBefore(activationBoundary)) {
            return false;
        }

        if (occurredAt.isAfter(Instant.now())) {
            return false;
        }

        var subjects = jdbc.query("""
            SELECT s.id
            FROM public.analytics_subjects s
            JOIN public.analytics_consents c
              ON c.subject_id = s.id
            WHERE s.user_id = ?
              AND c.analytics_allowed = TRUE
              AND c.policy_version = ?
              AND c.updated_at <= ?
            FOR UPDATE OF c
            """,
            (rs, row) -> rs.getObject("id", UUID.class),
            userId,
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION,
            java.time.OffsetDateTime.ofInstant(
                occurredAt,
                java.time.ZoneOffset.UTC
            )
        );

        if (subjects.size() != 1) {
            return false;
        }

        return events.insert(
            subjects.get(0),
            eventType,
            entityId,
            occurredAt,
            productId
        );
    }
}
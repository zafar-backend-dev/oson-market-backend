package uz.osonmarket.analytics.consent;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.persistence.UserRepository;
import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;

@Service
public class AnalyticsAdvertisementClickService {

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final boolean enabled;
    private final String activationAt;

    public AnalyticsAdvertisementClickService(
            JdbcTemplate jdbc,
            UserRepository users,
            @Value("${app.analytics.advertisement-attribution.enabled:false}")
            boolean enabled,
            @Value("${app.analytics.advertisement-attribution.activation-at:}")
            String activationAt) {

        this.jdbc = jdbc;
        this.users = users;
        this.enabled = enabled;
        this.activationAt = activationAt;
    }

    public boolean isEnabled() {
        return enabled && activationBoundary() != null;
    }

    private Instant activationBoundary() {

        if (activationAt == null
                || activationAt.isBlank()) {
            return null;
        }

        try {
            return Instant.parse(activationAt.trim());

        } catch (java.time.format.DateTimeParseException ex) {
            return null;
        }
    }

    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        timeout = 5
    )
    public boolean recordVerifiedClick(
            UUID userId,
            UUID advertisementId,
            UUID impressionId,
            UUID clickEventId) {

        if (!enabled
                || userId == null
                || advertisementId == null
                || impressionId == null
                || clickEventId == null) {
            return false;
        }

        Instant boundary = activationBoundary();

        if (boundary == null
                || boundary.isAfter(Instant.now())) {
            return false;
        }

        var user = users.findById(userId).orElse(null);

        if (user == null
                || !"USER".equals(String.valueOf(user.getRole()))
                || !"ACTIVE".equals(String.valueOf(user.getStatus()))
                || user.isReviewerTestAccount()) {
            return false;
        }

        var subjects = jdbc.query("""
            SELECT s.id
            FROM public.analytics_subjects s
            JOIN public.analytics_consents c
                ON c.subject_id = s.id
            WHERE s.user_id = ?
              AND c.analytics_allowed IS TRUE
              AND c.policy_version = ?
            FOR UPDATE OF c
            """,
            (rs, row) -> rs.getObject("id", UUID.class),
            userId,
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION
        );

        if (subjects.size() != 1) {
            return false;
        }

        UUID subjectId = subjects.get(0);

        int inserted = jdbc.update("""
            INSERT INTO public.analytics_advertisement_clicks (
                click_event_id,
                subject_id,
                advertisement_id,
                impression_id,
                channel,
                language,
                placement,
                clicked_at
            )

            SELECT
                click.event_id,
                subject.id,
                click.advertisement_id,
                click.impression_id,
                click.channel,
                LOWER(click.language),
                click.placement,
                click.created_at

            FROM public.advertisement_statistics_events click

            JOIN public.advertisement_statistics_events impression
                ON impression.advertisement_id =
                    click.advertisement_id
                AND impression.impression_id =
                    click.impression_id
                AND impression.event_type = 'IMPRESSION'
                AND impression.visitor_key = click.visitor_key
                AND impression.channel = click.channel
                AND impression.language = click.language
                AND impression.placement = click.placement
                AND impression.audience_mode =
                    click.audience_mode

            JOIN public.analytics_subjects subject
                ON subject.id = ?
                AND subject.user_id = ?

            JOIN public.analytics_consents consent
                ON consent.subject_id = subject.id

            WHERE click.event_id = ?
              AND click.advertisement_id = ?
              AND click.impression_id = ?
              AND click.event_type = 'CLICK'
              AND click.visitor_key = ?
              AND click.audience_mode = 'ALL_USERS'

              AND click.channel IN ('WEB', 'APP')
              AND LOWER(click.language) IN ('uz', 'ru')

              AND click.placement IN (
                  'HOME_BANNER',
                  'BETWEEN_CATEGORIES',
                  'BETWEEN_PRODUCTS',
                  'PRODUCT_DETAIL',
                  'HOME_POPUP',
                  'SEARCH_RESULTS'
              )

              AND consent.analytics_allowed IS TRUE
              AND consent.policy_version = ?

              AND impression.created_at <= click.created_at
              AND impression.created_at >= ?
              AND click.created_at >= ?
              AND click.created_at <= CURRENT_TIMESTAMP

              AND click.created_at >=
                  CURRENT_TIMESTAMP - INTERVAL '7 days'

              AND consent.updated_at <= impression.created_at

            ON CONFLICT DO NOTHING
            """,
            subjectId,
            userId,
            clickEventId,
            advertisementId,
            impressionId,
            "user:" + userId,
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION,
            OffsetDateTime.ofInstant(
                boundary, ZoneOffset.UTC),
            OffsetDateTime.ofInstant(
                boundary, ZoneOffset.UTC)
        );

        return inserted == 1;
    }
}
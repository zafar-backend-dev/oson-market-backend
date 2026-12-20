package uz.osonmarket.analytics.consent;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;

@Component
public class AnalyticsAdvertisementClickReconciliation {

    private static final Logger log =
        LoggerFactory.getLogger(
            AnalyticsAdvertisementClickReconciliation.class
        );

    private final JdbcTemplate jdbc;
    private final AnalyticsAdvertisementClickService clicks;
    private final boolean enabled;
    private final String activationAt;

    public AnalyticsAdvertisementClickReconciliation(
            JdbcTemplate jdbc,
            AnalyticsAdvertisementClickService clicks,
            @Value("${app.analytics.advertisement-attribution.enabled:false}")
            boolean enabled,
            @Value("${app.analytics.advertisement-attribution.activation-at:}")
            String activationAt) {

        this.jdbc = jdbc;
        this.clicks = clicks;
        this.enabled = enabled;
        this.activationAt = activationAt;
    }

    private record Candidate(
        UUID userId,
        UUID advertisementId,
        UUID impressionId,
        UUID clickEventId
    ) {}

    @Scheduled(
        initialDelay = 90000,
        fixedDelay = 60000
    )
    public void reconcile() {

        if (!enabled || !clicks.isEnabled()) {
            return;
        }

        try {
            recover();
        } catch (RuntimeException ex) {
            log.warn(
                "Advertisement click reconciliation failed: {}",
                ex.getClass().getSimpleName()
            );
        }
    }

    private void recover() {

        Instant boundary = Instant.parse(
            activationAt.trim()
        );

        if (boundary.isAfter(Instant.now())) {
            return;
        }

        Boolean available = jdbc.queryForObject("""
            SELECT
                to_regclass(
                    'public.advertisement_statistics_events'
                ) IS NOT NULL
                AND to_regclass(
                    'public.analytics_advertisement_clicks'
                ) IS NOT NULL
            """, Boolean.class);

        if (!Boolean.TRUE.equals(available)) {
            return;
        }

        var candidates = jdbc.query("""
            SELECT
                s.user_id,
                k.advertisement_id,
                k.impression_id,
                k.event_id

            FROM public.advertisement_statistics_events k

            JOIN public.analytics_subjects s
                ON k.visitor_key =
                    'user:' || CAST(s.user_id AS text)

            JOIN public.analytics_consents c
                ON c.subject_id = s.id

            JOIN public.users u
                ON u.id = s.user_id

            WHERE k.event_type = 'CLICK'
              AND k.audience_mode = 'ALL_USERS'

              AND k.created_at >= ?
              AND k.created_at >=
                  CURRENT_TIMESTAMP - INTERVAL '7 days'
              AND k.created_at <= CURRENT_TIMESTAMP

              AND u.role = 'USER'
              AND u.status = 'ACTIVE'

              AND c.analytics_allowed IS TRUE
              AND c.policy_version = ?
              AND c.updated_at <= k.created_at

              AND NOT EXISTS (
                  SELECT 1

                  FROM public.analytics_advertisement_clicks a

                  WHERE a.click_event_id = k.event_id
                     OR (
                         a.advertisement_id =
                             k.advertisement_id
                         AND a.impression_id =
                             k.impression_id
                     )
              )

              AND EXISTS (
                  SELECT 1

                  FROM public.advertisement_statistics_events i

                  WHERE i.event_type = 'IMPRESSION'
                    AND i.advertisement_id =
                        k.advertisement_id
                    AND i.impression_id =
                        k.impression_id
                    AND i.visitor_key = k.visitor_key
                    AND i.channel = k.channel
                    AND i.language = k.language
                    AND i.placement = k.placement
                    AND i.audience_mode = 'ALL_USERS'
                    AND i.created_at <= k.created_at
                    AND i.created_at >= ?
                    AND i.created_at >= c.updated_at
              )

            ORDER BY k.created_at, k.event_id

            LIMIT 200
            """,
            (rs, row) -> new Candidate(
                rs.getObject("user_id", UUID.class),
                rs.getObject(
                    "advertisement_id", UUID.class),
                rs.getObject(
                    "impression_id", UUID.class),
                rs.getObject(
                    "event_id", UUID.class)
            ),
            OffsetDateTime.ofInstant(
                boundary, ZoneOffset.UTC),
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION,
            OffsetDateTime.ofInstant(
                boundary, ZoneOffset.UTC)
        );

        for (Candidate candidate : candidates) {
            try {
                clicks.recordVerifiedClick(
                    candidate.userId(),
                    candidate.advertisementId(),
                    candidate.impressionId(),
                    candidate.clickEventId()
                );
            } catch (RuntimeException ex) {
                log.warn(
                    "Advertisement click recovery failed: {}",
                    ex.getClass().getSimpleName()
                );
            }
        }
    }
}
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

import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;
import uz.osonmarket.auth.persistence.UserRepository;

@Service
public class AnalyticsAdvertisementOrderService {

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final boolean enabled;
    private final String activationAt;

    public AnalyticsAdvertisementOrderService(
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

    private Instant boundary() {

        if (!enabled
                || activationAt == null
                || activationAt.isBlank()) {
            return null;
        }

        try {
            Instant value = Instant.parse(
                activationAt.trim()
            );

            return value.isAfter(Instant.now())
                ? null
                : value;

        } catch (java.time.format.DateTimeParseException ex) {
            return null;
        }
    }

    public boolean isEnabled() {
        return boundary() != null;
    }

    @Transactional(
        propagation = Propagation.REQUIRES_NEW,
        timeout = 5
    )
    public boolean attributeOrder(
            UUID userId,
            UUID orderId) {

        Instant activation = boundary();

        if (activation == null
                || userId == null
                || orderId == null) {
            return false;
        }

        var user = users.findById(userId).orElse(null);

        if (user == null
                || !"USER".equals(
                    String.valueOf(user.getRole()))
                || !"ACTIVE".equals(
                    String.valueOf(user.getStatus()))
                || user.isReviewerTestAccount()) {
            return false;
        }

        var subjects = jdbc.query("""
            SELECT s.id
            FROM public.analytics_subjects s
            JOIN public.analytics_consents c
                ON c.subject_id = s.id
            JOIN public.users u
                ON u.id = s.user_id
            WHERE s.user_id = ?
              AND u.role = 'USER'
              AND u.status = 'ACTIVE'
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
            INSERT INTO
                public.analytics_advertisement_attributions (
                    order_id,
                    subject_id,
                    click_event_id,
                    order_created_at
                )

            SELECT
                o.id,
                s.id,
                candidate.click_event_id,
                o.placed_at

            FROM public.orders o

            JOIN public.analytics_subjects s
                ON s.id = ?
                AND s.user_id = o.user_id

            JOIN public.analytics_consents c
                ON c.subject_id = s.id

            JOIN public.users u
                ON u.id = o.user_id

            JOIN LATERAL (
                SELECT
                    ac.click_event_id,
                    ac.clicked_at

                FROM public.analytics_advertisement_clicks ac

                WHERE ac.subject_id = s.id

                  AND ac.clicked_at <= o.placed_at

                  AND ac.clicked_at >=
                      o.placed_at - INTERVAL '168 hours'

                  AND ac.clicked_at >= ?

                  AND ac.clicked_at >= c.updated_at

                ORDER BY
                    ac.clicked_at DESC,
                    ac.click_event_id DESC

                LIMIT 1

            ) candidate ON TRUE

            WHERE o.id = ?
              AND o.user_id = ?

              AND o.reviewer_test_order IS FALSE

              AND u.role = 'USER'
              AND u.status = 'ACTIVE'

              AND o.placed_at >= ?
              AND o.placed_at <= CURRENT_TIMESTAMP

              AND c.analytics_allowed IS TRUE
              AND c.policy_version = ?
              AND c.updated_at <= o.placed_at

            ON CONFLICT (order_id) DO UPDATE
                SET click_event_id = EXCLUDED.click_event_id,
                    attributed_at = CURRENT_TIMESTAMP

                WHERE analytics_advertisement_attributions.subject_id
                    = EXCLUDED.subject_id

                  AND EXISTS (
                      SELECT 1

                      FROM public.analytics_advertisement_clicks newer

                      JOIN public.analytics_advertisement_clicks previous
                        ON previous.click_event_id =
                           analytics_advertisement_attributions.click_event_id

                      WHERE newer.click_event_id =
                            EXCLUDED.click_event_id

                        AND newer.subject_id =
                            EXCLUDED.subject_id

                        AND previous.subject_id =
                            EXCLUDED.subject_id

                        AND (
                            newer.clicked_at,
                            newer.click_event_id
                        ) > (
                            previous.clicked_at,
                            previous.click_event_id
                        )
                  )
            """,
            subjectId,
            OffsetDateTime.ofInstant(
                activation, ZoneOffset.UTC),
            orderId,
            userId,
            OffsetDateTime.ofInstant(
                activation, ZoneOffset.UTC),
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION
        );

        return inserted == 1;
    }
}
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
public class AnalyticsAdvertisementOrderReconciliation {

    private static final Logger log =
        LoggerFactory.getLogger(
            AnalyticsAdvertisementOrderReconciliation.class
        );

    private final JdbcTemplate jdbc;
    private final AnalyticsAdvertisementOrderService orders;
    private final boolean enabled;
    private final String activationAt;

    public AnalyticsAdvertisementOrderReconciliation(
            JdbcTemplate jdbc,
            AnalyticsAdvertisementOrderService orders,
            @Value("${app.analytics.advertisement-attribution.enabled:false}")
            boolean enabled,
            @Value("${app.analytics.advertisement-attribution.activation-at:}")
            String activationAt) {

        this.jdbc = jdbc;
        this.orders = orders;
        this.enabled = enabled;
        this.activationAt = activationAt;
    }

    private record Candidate(
        UUID userId,
        UUID orderId
    ) {}

    @Scheduled(
        initialDelay = 120000,
        fixedDelay = 60000
    )
    public void reconcile() {

        if (!enabled || !orders.isEnabled()) {
            return;
        }

        try {
            recover();
        } catch (RuntimeException ex) {
            log.warn(
                "Advertisement order reconciliation failed: {}",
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
                    'public.analytics_advertisement_clicks'
                ) IS NOT NULL
                AND to_regclass(
                    'public.analytics_advertisement_attributions'
                ) IS NOT NULL
            """, Boolean.class);

        if (!Boolean.TRUE.equals(available)) {
            return;
        }

        var candidates = jdbc.query("""
            SELECT
                o.user_id,
                o.id AS order_id

            FROM public.orders o

            JOIN public.analytics_subjects s
                ON s.user_id = o.user_id

            JOIN public.analytics_consents c
                ON c.subject_id = s.id

            JOIN public.users u
                ON u.id = o.user_id

            WHERE o.placed_at >= ?
              AND o.placed_at >=
                  CURRENT_TIMESTAMP - INTERVAL '7 days'
              AND o.placed_at <= CURRENT_TIMESTAMP

              AND o.reviewer_test_order IS FALSE

              AND u.role = 'USER'
              AND u.status = 'ACTIVE'

              AND c.analytics_allowed IS TRUE
              AND c.policy_version = ?
              AND c.updated_at <= o.placed_at

              AND (
                  NOT EXISTS (
                      SELECT 1

                      FROM public.analytics_advertisement_attributions a

                      WHERE a.order_id = o.id
                  )

                  OR EXISTS (
                      SELECT 1

                      FROM public.analytics_advertisement_attributions a

                      JOIN public.analytics_advertisement_clicks previous
                        ON previous.click_event_id = a.click_event_id
                        AND previous.subject_id = a.subject_id

                      JOIN public.analytics_advertisement_clicks newer
                        ON newer.subject_id = a.subject_id

                      WHERE a.order_id = o.id
                        AND a.subject_id = s.id

                        AND newer.clicked_at <= o.placed_at

                        AND newer.clicked_at >=
                            o.placed_at - INTERVAL '168 hours'

                        AND newer.clicked_at >= c.updated_at

                        AND (
                            newer.clicked_at,
                            newer.click_event_id
                        ) > (
                            previous.clicked_at,
                            previous.click_event_id
                        )
                  )
              )

              AND EXISTS (
                  SELECT 1

                  FROM public.analytics_advertisement_clicks k

                  WHERE k.subject_id = s.id
                    AND k.clicked_at <= o.placed_at
                    AND k.clicked_at >=
                        o.placed_at - INTERVAL '168 hours'
                    AND k.clicked_at >= ?
                    AND k.clicked_at >= c.updated_at
              )

            ORDER BY o.placed_at, o.id

            LIMIT 200
            """,
            (rs, row) -> new Candidate(
                rs.getObject("user_id", UUID.class),
                rs.getObject("order_id", UUID.class)
            ),
            OffsetDateTime.ofInstant(
                boundary, ZoneOffset.UTC),
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION,
            OffsetDateTime.ofInstant(
                boundary, ZoneOffset.UTC)
        );

        for (Candidate candidate : candidates) {
            try {
                orders.attributeOrder(
                    candidate.userId(),
                    candidate.orderId()
                );
            } catch (RuntimeException ex) {
                log.warn(
                    "Advertisement attribution recovery failed: {}",
                    ex.getClass().getSimpleName()
                );
            }
        }
    }
}
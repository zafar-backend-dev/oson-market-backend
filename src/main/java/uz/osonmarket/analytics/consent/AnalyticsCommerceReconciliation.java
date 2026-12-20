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

import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;

@Component
public class AnalyticsCommerceReconciliation {

    private static final Logger log =
        LoggerFactory.getLogger(
            AnalyticsCommerceReconciliation.class);

    private final JdbcTemplate jdbc;
    private final AnalyticsServerEventService events;
    private final boolean enabled;

    @Value("${app.analytics.server-events.activation-at:}")
    private String activationAt;

    private record Candidate(
        UUID entityId,
        UUID userId,
        EventType eventType,
        Instant occurredAt
    ) {}

    public AnalyticsCommerceReconciliation(
            JdbcTemplate jdbc,
            AnalyticsServerEventService events,
            @Value("${app.analytics.server-events.enabled:false}")
            boolean enabled) {

        this.jdbc = jdbc;
        this.events = events;
        this.enabled = enabled;
    }

    @Scheduled(
        fixedDelay = 60000,
        initialDelay = 90000
    )
    public void reconcile() {

        if (!enabled
                || activationAt == null
                || activationAt.isBlank()) {
            return;
        }

        try {

            Instant boundary =
                Instant.parse(activationAt.trim());

            if (!tableExists("analytics_server_events")) {
                return;
            }

            recoverOrders(boundary);
            recoverPayments(boundary);

        } catch (RuntimeException failure) {

            log.warn(
                "Commerce analytics recovery skipped: {}",
                failure.getClass().getSimpleName()
            );
        }
    }

    private boolean tableExists(String name) {

        return Boolean.TRUE.equals(
            jdbc.queryForObject(
                "SELECT to_regclass(?) IS NOT NULL",
                Boolean.class,
                "public." + name
            )
        );
    }

    private void recoverOrders(Instant boundary) {

        try {

            if (!tableExists("orders")
                    || !tableExists("order_status_history")) {
                return;
            }

            String source = """
                SELECT
                    o.id AS entity_id,
                    o.user_id,
                    'ORDER_CREATED' AS event_type,
                    o.placed_at AS occurred_at

                FROM public.orders o

                WHERE o.user_id IS NOT NULL
                  AND o.reviewer_test_order IS FALSE

                UNION ALL

                SELECT
                    o.id AS entity_id,
                    o.user_id,

                    CASE
                        WHEN h.new_status::text = 'CANCELLED'
                        THEN 'ORDER_CANCELLED'

                        WHEN h.new_status::text IN (
                            'PICKED_UP', 'DELIVERED'
                        )
                        THEN 'ORDER_COMPLETED'
                    END AS event_type,

                    h.created_at AS occurred_at

                FROM public.order_status_history h

                JOIN public.orders o
                    ON o.id = h.order_id

                WHERE o.user_id IS NOT NULL
                  AND o.reviewer_test_order IS FALSE
                  AND h.old_status IS DISTINCT FROM h.new_status
                  AND h.new_status::text IN (
                      'CANCELLED',
                      'PICKED_UP',
                      'DELIVERED'
                  )
                  AND h.note IS DISTINCT FROM
                      'Account deletion requested'
                """;

            recover(source, "ORDER", boundary);

        } catch (RuntimeException failure) {

            log.warn(
                "Order analytics recovery skipped: {}",
                failure.getClass().getSimpleName()
            );
        }
    }

    private void recoverPayments(Instant boundary) {

        try {

            if (!tableExists("payments")
                    || !tableExists("payment_status_history")
                    || !tableExists("payment_transactions")
                    || !tableExists("order_status_history")) {
                return;
            }

            String source = """
                SELECT
                    p.id AS entity_id,
                    o.user_id,

                    CASE

                        WHEN h.new_status::text = 'APPROVED'
                         AND EXISTS (
                             SELECT 1
                             FROM public.payment_transactions t
                             WHERE t.payment_id = p.id
                               AND t.kind = 'PAYMENT_CAPTURE'
                         )
                        THEN 'PAYMENT_SUCCEEDED'

                        WHEN h.new_status::text = 'REJECTED'
                        THEN 'PAYMENT_FAILED'

                        WHEN h.new_status::text = 'CANCELLED'
                         AND p.payment_method_code = 'CASH'
                         AND h.reason_code = 'ORDER_CANCELLED'
                        THEN 'PAYMENT_CANCELLED'

                        ELSE NULL

                    END AS event_type,

                    h.created_at AS occurred_at

                FROM public.payment_status_history h

                JOIN public.payments p
                    ON p.id = h.payment_id

                JOIN public.orders o
                    ON o.id = p.order_id

                WHERE o.user_id IS NOT NULL
                  AND o.reviewer_test_order IS FALSE
                  AND p.hamyon_attempt_id IS NULL
                  AND h.old_status IS DISTINCT FROM h.new_status

                  AND NOT EXISTS (
                      SELECT 1
                      FROM public.order_status_history oh
                      WHERE oh.order_id = o.id
                        AND oh.new_status::text = 'CANCELLED'
                        AND oh.note = 'Account deletion requested'
                        AND h.new_status::text = 'CANCELLED'
                  )
                """;

            recover(source, "PAYMENT", boundary);

        } catch (RuntimeException failure) {

            log.warn(
                "Payment analytics recovery skipped: {}",
                failure.getClass().getSimpleName()
            );
        }
    }

    private void recover(
            String source,
            String entityType,
            Instant boundary) {

        String sql = """
            WITH business_events AS (
                %s
            )

            SELECT
                b.entity_id,
                b.user_id,
                b.event_type,
                MIN(b.occurred_at) AS occurred_at

            FROM business_events b

            JOIN public.analytics_subjects s
                ON s.user_id = b.user_id

            JOIN public.analytics_consents c
                ON c.subject_id = s.id

            JOIN public.analytics_event_types registry
                ON registry.code = b.event_type
                AND registry.enabled IS TRUE

            WHERE b.event_type IS NOT NULL
              AND b.occurred_at >= ?
              AND b.occurred_at >=
                  CURRENT_TIMESTAMP - INTERVAL '7 days'
              AND b.occurred_at <= CURRENT_TIMESTAMP

              AND c.analytics_allowed IS TRUE
              AND c.policy_version = ?
              AND c.updated_at <= b.occurred_at

              AND NOT EXISTS (
                  SELECT 1
                  FROM public.analytics_server_events a
                  WHERE a.entity_type = ?
                    AND a.entity_id = b.entity_id
                    AND a.event_type = b.event_type
              )

            GROUP BY
                b.entity_id,
                b.user_id,
                b.event_type

            ORDER BY
                MIN(b.occurred_at),
                b.entity_id,
                b.event_type

            LIMIT 200
            """.formatted(source);

        var candidates = jdbc.query(
            sql,
            (rs, row) -> new Candidate(
                rs.getObject("entity_id", UUID.class),
                rs.getObject("user_id", UUID.class),
                EventType.valueOf(
                    rs.getString("event_type")),
                rs.getTimestamp("occurred_at").toInstant()
            ),
            OffsetDateTime.ofInstant(
                boundary, ZoneOffset.UTC),
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION,
            entityType
        );

        for (Candidate candidate : candidates) {

            try {

                events.record(
                    candidate.userId(),
                    candidate.eventType(),
                    candidate.entityId(),
                    candidate.occurredAt(),
                    false
                );

            } catch (RuntimeException failure) {

                log.warn(
                    "Commerce analytics candidate skipped: {}",
                    failure.getClass().getSimpleName()
                );
            }
        }
    }
}
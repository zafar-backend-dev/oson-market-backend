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
public class AnalyticsHamyonReservationReconciliation {

    private static final Logger log =
        LoggerFactory.getLogger(
            AnalyticsHamyonReservationReconciliation.class);

    private final JdbcTemplate jdbc;
    private final AnalyticsServerEventService events;
    private final boolean enabled;

    @Value("${app.analytics.server-events.activation-at:}")
    private String activationAt;

    private record Candidate(
        UUID attemptId,
        UUID userId,
        EventType eventType,
        Instant occurredAt
    ) {}

    public AnalyticsHamyonReservationReconciliation(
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
        initialDelay = 60000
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

            boolean available = Boolean.TRUE.equals(
                jdbc.queryForObject("""
                    SELECT
                        to_regclass(
                            'public.analytics_server_events'
                        ) IS NOT NULL
                        AND to_regclass(
                            'public.hamyon_v2_events'
                        ) IS NOT NULL
                    """, Boolean.class));

            if (!available) {
                return;
            }

            var candidates = jdbc.query("""
                WITH source_events AS (
                    SELECT
                        h.id AS attempt_id,
                        h.user_id,
                        e.created_at AS occurred_at,

                        CASE

                            WHEN e.event_type = 'FINANCIAL_CAPTURE'
                             AND e.previous_state = 'PAID'
                             AND e.new_state = 'CONFIRMED'
                             AND h.state = 'CONFIRMED'
                             AND h.provider_paid_at IS NOT NULL
                             AND h.confirmed_at IS NOT NULL
                             AND EXISTS (
                                 SELECT 1
                                 FROM public.payment_transactions t
                                 WHERE t.hamyon_attempt_id = h.id
                                   AND t.kind = 'PAYMENT_CAPTURE'
                             )
                            THEN 'PAYMENT_SUCCEEDED'

                            WHEN e.event_type = 'REQUEST_NOT_DISPATCHED'
                             AND e.new_state = 'FAILED'
                             AND h.state = 'FAILED'
                             AND h.provider_payment_id IS NULL
                            THEN 'PAYMENT_FAILED'

                            WHEN e.event_type IN (
                                'RESERVATION_EXPIRED',
                                'CUSTOMER_LEFT',
                                'WAIT_TIMEOUT',
                                'CANCEL_RECONCILED'
                            )
                             AND h.state IN ('LEFT', 'CANCELLED')
                            THEN 'PAYMENT_CANCELLED'

                            ELSE NULL

                        END AS event_type

                    FROM public.hamyon_v2_events e

                    JOIN public.hamyon_v2_payments h
                        ON h.id = e.payment_id

                    JOIN public.orders o
                        ON o.id = h.order_id

                    JOIN public.analytics_subjects s
                        ON s.user_id = h.user_id

                    JOIN public.analytics_consents c
                        ON c.subject_id = s.id

                    WHERE e.created_at >= ?
                      AND e.created_at >=
                          CURRENT_TIMESTAMP - INTERVAL '7 days'
                      AND e.created_at <= CURRENT_TIMESTAMP

                      AND h.user_id IS NOT NULL
                      AND h.user_id = o.user_id
                      AND o.reviewer_test_order IS FALSE
                      AND h.reconciliation_required IS FALSE

                      AND c.analytics_allowed IS TRUE
                      AND c.policy_version = ?
                      AND c.updated_at <= e.created_at

                      AND (
                          h.state = 'CONFIRMED'
                          OR (
                              h.provider_paid_at IS NULL
                              AND h.confirmed_at IS NULL
                              AND NOT EXISTS (
                                  SELECT 1
                                  FROM public.payments p
                                  WHERE p.hamyon_attempt_id = h.id
                              )
                              AND NOT EXISTS (
                                  SELECT 1
                                  FROM public.payment_transactions t
                                  WHERE t.hamyon_attempt_id = h.id
                              )
                          )
                      )
                )

                SELECT
                    source.attempt_id,
                    source.user_id,
                    source.event_type,
                    MIN(source.occurred_at) AS occurred_at

                FROM source_events source

                JOIN public.analytics_event_types registry
                    ON registry.code = source.event_type
                    AND registry.enabled IS TRUE

                WHERE source.event_type IS NOT NULL

                  AND NOT EXISTS (
                      SELECT 1
                      FROM public.analytics_server_events a
                      WHERE a.entity_type = 'PAYMENT'
                        AND a.entity_id = source.attempt_id
                        AND a.event_type = source.event_type
                  )

                GROUP BY
                    source.attempt_id,
                    source.user_id,
                    source.event_type

                ORDER BY MIN(source.occurred_at),
                         source.attempt_id

                LIMIT 200
                """,
                (rs, row) -> new Candidate(
                    rs.getObject("attempt_id", UUID.class),
                    rs.getObject("user_id", UUID.class),
                    EventType.valueOf(
                        rs.getString("event_type")),
                    rs.getTimestamp("occurred_at").toInstant()
                ),
                OffsetDateTime.ofInstant(
                    boundary, ZoneOffset.UTC),
                AnalyticsConsentValidator.CURRENT_POLICY_VERSION
            );

            for (Candidate candidate : candidates) {

                try {

                    events.record(
                        candidate.userId(),
                        candidate.eventType(),
                        candidate.attemptId(),
                        candidate.occurredAt(),
                        false
                    );

                } catch (RuntimeException failure) {

                    log.warn(
                        "Hamyon analytics candidate skipped: {}",
                        failure.getClass().getSimpleName()
                    );
                }
            }

        } catch (RuntimeException failure) {

            log.warn(
                "Hamyon analytics reconciliation skipped: {}",
                failure.getClass().getSimpleName()
            );
        }
    }
}
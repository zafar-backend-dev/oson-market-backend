package uz.osonmarket.payment;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import uz.osonmarket.analytics.consent.AnalyticsPaymentEvents;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class HamyonV2Scheduler {

    @Autowired
    private AnalyticsPaymentEvents analyticsPaymentEvents;

    @Value("${app.analytics.server-events.enabled:false}")
    private boolean serverAnalyticsEnabled;

    private record CancelledAttempt(
            UUID attemptId,
            UUID userId,
            boolean reviewerTest,
            Instant occurredAt) {
    }

    private void trackCancelledAttempts(
            List<CancelledAttempt> attempts) {

        if (analyticsPaymentEvents == null) {
            return;
        }

        for (CancelledAttempt attempt : attempts) {

            if (attempt.userId() == null
                    || attempt.reviewerTest()) {
                continue;
            }
            analyticsPaymentEvents.afterCommit(
                    attempt.userId(),
                    attempt.attemptId(),
                    EventType.PAYMENT_CANCELLED,
                    attempt.occurredAt(),
                    attempt.reviewerTest());
        }
    }

    private static final Logger log =
            LoggerFactory.getLogger(HamyonV2Scheduler.class);

    private final JdbcTemplate jdbc;
    private final HamyonV2StatusService status;
    private final HamyonV2SettlementService settlement;
    private final HamyonV2ConfigurationService configuration;
    private final TransactionTemplate transaction;

    HamyonV2Scheduler(
            JdbcTemplate jdbc,
            HamyonV2StatusService status,
            HamyonV2SettlementService settlement,
            HamyonV2ConfigurationService configuration,
            PlatformTransactionManager manager) {

        this.jdbc = jdbc;
        this.status = status;
        this.settlement = settlement;
        this.configuration = configuration;
        this.transaction = new TransactionTemplate(manager);
    }

    // HAMYON-UNIFIED-FAST-PAYMENT
    @Scheduled(fixedDelay = 1000)
    public void tick() {

        if (!configuration.enabled()) {
            return;
        }

        try {
            transaction.executeWithoutResult(tx -> {
                cancelExpiredWaitingPayments();

                jdbc.queryForObject(
                        "SELECT advance_hamyon_v2_queue()",
                        Integer.class);
            });

            verifyNext();

            transaction.executeWithoutResult(tx -> {
                reconcileCancelled();
                jdbc.queryForObject(
                        "SELECT advance_hamyon_v2_queue()",
                        Integer.class);
            });

        } catch (RuntimeException failure) {
            log.warn("Hamyon V2 status processing failed: {}",
                    failure.getClass().getSimpleName());
        }

        try {
            markMissingCallbacks();
            settleNext();

        } catch (RuntimeException failure) {
            log.warn("Hamyon V2 settlement processing failed: {}",
                    failure.getClass().getSimpleName());
        }
    }

    // PAY-002: Maximum FIFO waiting time is 300 seconds.
    private void cancelExpiredWaitingPayments() {

        jdbc.queryForList(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        if (!serverAnalyticsEnabled) {
            int affected = jdbc.update("""
                WITH expired AS (
                    UPDATE hamyon_v2_payments h
                    SET state = 'CANCELLED',
                        failure_code = 'WAIT_TIMEOUT',
                        cancelled_at = clock_timestamp(),
                        updated_at = clock_timestamp()
                    WHERE h.state = 'WAITING'
                      AND h.provider_payment_id IS NULL
                      AND h.provider_paid_at IS NULL
                      AND h.complete_received_at IS NULL
                      AND h.reconciliation_required IS FALSE
                      AND h.created_at <=
                          clock_timestamp() - interval '300 seconds'
                      AND NOT EXISTS (
                          SELECT 1 FROM payments p
                          WHERE p.hamyon_attempt_id = h.id
                      )
                      AND NOT EXISTS (
                          SELECT 1 FROM payment_transactions t
                          WHERE t.hamyon_attempt_id = h.id
                      )
                    RETURNING h.id
                )
                    INSERT INTO hamyon_v2_events (
                        payment_id,
                        event_type,
                        previous_state,
                        new_state
                    )
                    SELECT id,
                           'WAIT_TIMEOUT',
                           'WAITING',
                           'CANCELLED'
                    FROM expired
                """);

            if (affected > 0) {
                log.info("Hamyon FIFO waiting payments cancelled: {}", affected);
            }

            return;
        }

        var cancelled = jdbc.query("""
                WITH expired AS (
                    UPDATE hamyon_v2_payments h
                    SET state = 'CANCELLED',
                        failure_code = 'WAIT_TIMEOUT',
                        cancelled_at = clock_timestamp(),
                        updated_at = clock_timestamp()
                    WHERE h.state = 'WAITING'
                      AND h.provider_payment_id IS NULL
                      AND h.provider_paid_at IS NULL
                      AND h.complete_received_at IS NULL
                      AND h.reconciliation_required IS FALSE
                      AND h.created_at <=
                          clock_timestamp() - interval '300 seconds'
                      AND NOT EXISTS (
                          SELECT 1 FROM payments p
                          WHERE p.hamyon_attempt_id = h.id
                      )
                      AND NOT EXISTS (
                          SELECT 1 FROM payment_transactions t
                          WHERE t.hamyon_attempt_id = h.id
                      )
                    RETURNING h.id
                ), recorded AS (
                    INSERT INTO hamyon_v2_events (
                        payment_id,
                        event_type,
                        previous_state,
                        new_state
                    )
                    SELECT id,
                           'WAIT_TIMEOUT',
                           'WAITING',
                           'CANCELLED'
                    FROM expired
                    RETURNING payment_id
                )
                SELECT h.id,
                       CASE
                           WHEN h.user_id = o.user_id
                           THEN h.user_id
                           ELSE NULL
                       END AS user_id,
                       o.reviewer_test_order,
                       clock_timestamp() AS occurred_at
                FROM recorded r
                JOIN hamyon_v2_payments h
                    ON h.id = r.payment_id
                JOIN orders o ON o.id = h.order_id
                """,
                (rs, row) -> new CancelledAttempt(
                        rs.getObject("id", UUID.class),
                        rs.getObject("user_id", UUID.class),
                        rs.getBoolean("reviewer_test_order"),
                        rs.getTimestamp("occurred_at").toInstant()));

        trackCancelledAttempts(cancelled);

        if (!cancelled.isEmpty()) {
            log.info(
                    "Hamyon FIFO waiting payments cancelled: {}",
                    cancelled.size());
        }
    }


    private void reconcileCancelled() {

        jdbc.queryForList(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        if (!serverAnalyticsEnabled) {
            int affected = jdbc.update("""
                WITH resolved AS (
                    UPDATE hamyon_v2_payments h
                    SET reconciliation_required = FALSE,
                        failure_code = NULL,
                        updated_at = clock_timestamp()
                    WHERE h.state = 'CANCELLED'
                      AND h.provider_status = 'cancel'
                      AND h.provider_payment_id IS NOT NULL
                      AND h.provider_paid_at IS NULL
                      AND h.complete_received_at IS NOT NULL
                      AND h.cancelled_at >= h.expires_at
                      AND h.reconciliation_required IS TRUE
                      AND h.failure_code = 'RECONCILIATION_REQUIRED'
                  AND FALSE /* Bank attribution safety hold */
                      AND NOT EXISTS (
                          SELECT 1 FROM payments p
                          WHERE p.hamyon_attempt_id = h.id
                      )
                      AND NOT EXISTS (
                          SELECT 1 FROM payment_transactions t
                          WHERE t.hamyon_attempt_id = h.id
                      )
                    RETURNING h.id
                )
                    INSERT INTO hamyon_v2_events (
                        payment_id,
                        event_type,
                        previous_state,
                        new_state
                    )
                    SELECT id,
                           'CANCEL_RECONCILED',
                           'CANCELLED',
                           'CANCELLED'
                    FROM resolved
                """);

            if (affected > 0) {
                log.info("Hamyon cancelled payments reconciled: {}", affected);
            }

            return;
        }

        var resolved = jdbc.query("""
                WITH resolved AS (
                    UPDATE hamyon_v2_payments h
                    SET reconciliation_required = FALSE,
                        failure_code = NULL,
                        updated_at = clock_timestamp()
                    WHERE h.state = 'CANCELLED'
                      AND h.provider_status = 'cancel'
                      AND h.provider_payment_id IS NOT NULL
                      AND h.provider_paid_at IS NULL
                      AND h.complete_received_at IS NOT NULL
                      AND h.cancelled_at >= h.expires_at
                      AND h.reconciliation_required IS TRUE
                      AND h.failure_code = 'RECONCILIATION_REQUIRED'
                  AND FALSE /* Bank attribution safety hold */
                      AND NOT EXISTS (
                          SELECT 1 FROM payments p
                          WHERE p.hamyon_attempt_id = h.id
                      )
                      AND NOT EXISTS (
                          SELECT 1 FROM payment_transactions t
                          WHERE t.hamyon_attempt_id = h.id
                      )
                    RETURNING h.id
                ), recorded AS (
                    INSERT INTO hamyon_v2_events (
                        payment_id,
                        event_type,
                        previous_state,
                        new_state
                    )
                    SELECT id,
                           'CANCEL_RECONCILED',
                           'CANCELLED',
                           'CANCELLED'
                    FROM resolved
                    RETURNING payment_id
                )
                SELECT h.id,
                       CASE
                           WHEN h.user_id = o.user_id
                           THEN h.user_id
                           ELSE NULL
                       END AS user_id,
                       o.reviewer_test_order,
                       clock_timestamp() AS occurred_at
                FROM recorded r
                JOIN hamyon_v2_payments h
                    ON h.id = r.payment_id
                JOIN orders o ON o.id = h.order_id
                """,
                (rs, row) -> new CancelledAttempt(
                        rs.getObject("id", UUID.class),
                        rs.getObject("user_id", UUID.class),
                        rs.getBoolean("reviewer_test_order"),
                        rs.getTimestamp("occurred_at").toInstant()));

        trackCancelledAttempts(resolved);

        if (!resolved.isEmpty()) {
            log.info(
                    "Hamyon cancelled payments reconciled: {}",
                    resolved.size());
        }
    }

    private void verifyNext() {

        UUID attempt = jdbc.query("""
                SELECT p.id
                FROM hamyon_v2_payments p
                WHERE p.provider_payment_id IS NOT NULL
                  AND p.state IN (
                      'PENDING', 'EXPIRED', 'UNKNOWN', 'REVIEW'
                  )
                  AND (p.provider_status IS DISTINCT FROM 'paid' OR p.failure_code = 'LEGACY_IMPORT_PENDING')
                  AND p.failure_code IS DISTINCT FROM 'STATUS_MISMATCH'
                  AND (
                      p.complete_received_at IS NOT NULL
                      OR p.expires_at <= clock_timestamp()
                      OR EXISTS (
                          SELECT 1
                          FROM hamyon_v2_events e
                          WHERE e.payment_id = p.id
                            AND e.event_type =
                                'MERCHANT_CANCEL_REQUESTED'
                      )
                  )
                  AND (
                      (
    p.updated_at <=
        clock_timestamp() - interval '30 seconds'
    OR (
        p.state = 'EXPIRED'
        AND p.failure_code IS NULL
        AND p.provider_status IS DISTINCT FROM 'pending'
    )
)
                      OR (
                          p.state IN ('PENDING', 'EXPIRED')
                          AND p.complete_received_at IS NOT NULL
                          AND p.updated_at = p.complete_received_at
                          AND p.failure_code IS NULL
                      )
                  )
                ORDER BY
                    CASE WHEN p.complete_received_at IS NOT NULL
                              AND p.state = 'PENDING'
                         THEN 0 ELSE 1 END,
                    p.updated_at, p.queue_seq
                LIMIT 1
                """,
                (rs, row) -> rs.getObject("id", UUID.class))
                .stream()
                .findFirst()
                .orElse(null);

        if (attempt != null) {
            status.verify(attempt);
        }
    }

    // PAY-003: Identify paid attempts without complete callback.
    private void markMissingCallbacks() {

        jdbc.update("""
                UPDATE hamyon_v2_payments
                SET failure_code = 'CALLBACK_MISSING',
                    reconciliation_required = TRUE,
                    updated_at = clock_timestamp()
                WHERE state = 'PAID'
                  AND provider_status = 'paid'
                  AND complete_received_at IS NULL
                  AND expires_at <= clock_timestamp()
                  AND failure_code IS NULL
                """);
    }

    private void settleNext() {

        var attempts = jdbc.query("""
                SELECT id
                FROM hamyon_v2_payments
                WHERE state = 'PAID'
                  AND provider_status = 'paid'
                  AND complete_received_at IS NOT NULL
                  AND provider_paid_at IS NOT NULL
                  AND provider_paid_at <= clock_timestamp()
                  AND provider_paid_at < expires_at
                  AND (
                      failure_code IS DISTINCT FROM 'SETTLEMENT_RETRY'
                      OR updated_at <=
                          clock_timestamp() - interval '60 seconds'
                  )
                ORDER BY updated_at, queue_seq
                LIMIT 10
                """,
                (rs, row) -> rs.getObject("id", UUID.class));

        for (UUID attempt : attempts) {

            try {
                boolean confirmed = settlement.settle(attempt);

                if (!confirmed) {
                    defer(attempt);
                }

            } catch (RuntimeException failure) {

                log.warn("Hamyon settlement failed for {}: {}",
                        attempt,
                        failure instanceof uz.osonmarket.auth.api.AuthException auth
                            ? auth.code()
                            : failure.getClass().getSimpleName());

                defer(attempt);
            }
        }
    }

    private void defer(UUID attempt) {

        jdbc.update("""
                UPDATE hamyon_v2_payments
                SET failure_code = 'SETTLEMENT_RETRY',
                    reconciliation_required = TRUE,
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND state = 'PAID'
                """, attempt);
    }
}
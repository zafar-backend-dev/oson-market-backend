package uz.osonmarket.payment;

import uz.osonmarket.analytics.consent.AnalyticsHamyonEvents;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class HamyonV2StatusService {

    @Autowired
    private AnalyticsHamyonEvents analyticsHamyonEvents;

    private final JdbcTemplate jdbc;
    private final HamyonApiClient client;
    private final HamyonV2ConfigurationService configuration;
    private final TransactionTemplate transaction;

    public HamyonV2StatusService(
            JdbcTemplate jdbc,
            HamyonApiClient client,
            HamyonV2ConfigurationService configuration,
            PlatformTransactionManager manager) {

        this.jdbc = jdbc;
        this.client = client;
        this.configuration = configuration;
        this.transaction = new TransactionTemplate(manager);
    }

    @Transactional(propagation = Propagation.NEVER)
    public void verify(UUID attemptId) {

        if (!configuration.enabled()) {
            return;
        }

        Target target = transaction.execute(tx -> claim(attemptId));

        if (target == null) {
            return;
        }

        HamyonApiClient.Status result;

        try {
            result = client.status(target.paymentId());

        } catch (HamyonApiClient.StatusFailure failure) {

            if ("rateLimited".equals(failure.getMessage())) {
                long delay = Math.min(
                        31536000000L,
                        Math.max(30L, failure.retryAfterSeconds()));

                jdbc.update("""
                        UPDATE electronic_payment_settings
                        SET next_status_http_at = GREATEST(
                            next_status_http_at,
                            clock_timestamp() + ? * interval '1 second'
                        )
                        WHERE id = 1
                        """, delay);
            }

            recordFailure(target.id(), "STATUS_UNAVAILABLE");
            return;

        } catch (RuntimeException failure) {
            recordFailure(target.id(), "STATUS_UNAVAILABLE");
            return;
        }

        transaction.executeWithoutResult(tx ->
                apply(target, result));
    }

    private Target claim(UUID attemptId) {

        // Acquire shared lock before settings and payment locks.
        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        boolean slot = !jdbc.queryForList("""
                SELECT id
                FROM electronic_payment_settings
                WHERE id = 1
                  AND next_status_http_at <= clock_timestamp()
                FOR UPDATE SKIP LOCKED
                """).isEmpty();

        if (!slot) {
            return null;
        }

        Target target = jdbc.query("""
                SELECT id, shop_id, amount,
                       provider_payment_id, expires_at
                FROM hamyon_v2_payments
                WHERE id = ?
                  AND provider_payment_id IS NOT NULL
                  AND state IN (
                      'PENDING', 'EXPIRED', 'UNKNOWN', 'REVIEW'
                  )
                  AND (provider_status IS DISTINCT FROM 'paid' OR failure_code = 'LEGACY_IMPORT_PENDING')
                FOR UPDATE
                """,
                (rs, row) -> new Target(
                        rs.getObject("id", UUID.class),
                        rs.getString("shop_id"),
                        rs.getBigDecimal("amount"),
                        rs.getString("provider_payment_id"),
                        rs.getTimestamp("expires_at") == null
                            ? null
                            : rs.getTimestamp("expires_at").toInstant()),
                attemptId)
                .stream()
                .findFirst()
                .orElse(null);

        if (target != null) {
            jdbc.update("""
                    UPDATE electronic_payment_settings
                    SET next_status_http_at =
                        clock_timestamp() + interval '15 seconds'
                    WHERE id = 1
                    """);
        }

        return target;
    }

    private void apply(
            Target target,
            HamyonApiClient.Status result) {

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        String previous = jdbc.query("""
                SELECT state
                FROM hamyon_v2_payments
                WHERE id = ?
                  AND provider_payment_id = ?
                  AND state IN (
                      'PENDING', 'EXPIRED', 'UNKNOWN', 'REVIEW'
                  )
                  AND (provider_status IS DISTINCT FROM 'paid' OR failure_code = 'LEGACY_IMPORT_PENDING')
                FOR UPDATE
                """,
                (rs, row) -> rs.getString(1),
                target.id(), target.paymentId())
                .stream()
                .findFirst()
                .orElse(null);

        if (previous == null) {
            return;
        }

        boolean valid =
                target.paymentId().equals(result.paymentId())
                && target.id().toString().equals(result.orderId())
                && target.shopId().equals(result.shopId())
                && target.amount().compareTo(result.amount()) == 0
                && result.createdAt() != null
                && !result.createdAt().isAfter(
                        Instant.now().plusSeconds(30))
                && (result.paidAt() == null
                    || !result.paidAt().isAfter(
                            Instant.now().plusSeconds(30)));

        if (!valid) {

            jdbc.update("""
                    UPDATE hamyon_v2_payments
                    SET state = 'REVIEW',
                        reconciliation_required = TRUE,
                        failure_code = 'STATUS_MISMATCH',
                        updated_at = clock_timestamp()
                    WHERE id = ?
                    """, target.id());

            event(target.id(), "STATUS_MISMATCH",
                    previous, "REVIEW");

            return;
        }

        String next = previous;
        String reason = null;

        switch (result.state()) {

            case "paid" -> {
                boolean late = target.expiresAt() == null
                        || result.paidAt() == null
                        || !result.paidAt().isBefore(
                                target.expiresAt());

                boolean afterCancellation = Boolean.TRUE.equals(jdbc.queryForObject(
                        "SELECT retry_closed_at IS NOT NULL FROM hamyon_v2_payments WHERE id = ?",
                        Boolean.class, target.id()));
                next = late || afterCancellation ? "REVIEW" : "PAID";
                reason = afterCancellation ? "PAID_AFTER_CANCEL" : late ? "LATE_PAYMENT" : null;
            }

            case "cancel" -> {
                next = "CANCELLED";
                reason = "RECONCILIATION_REQUIRED";
            }

            case "pending" -> {
                if ("PENDING".equals(previous)
                        && target.expiresAt() != null
                        && !target.expiresAt().isAfter(
                                Instant.now())) {

                    next = "EXPIRED";
                }
            }

            default -> {
                next = "REVIEW";
                reason = "UNKNOWN_PROVIDER_STATUS";
            }
        }

        jdbc.update("""
                UPDATE hamyon_v2_payments
                SET state = ?,
                    provider_status = ?,
                    provider_created_at = ?,
                    provider_paid_at = ?,
                    cancelled_at = CASE
                        WHEN ? = 'cancel'
                        THEN COALESCE(
                            cancelled_at, clock_timestamp()
                        )
                        ELSE cancelled_at
                    END,
                    reconciliation_required = TRUE,
                    failure_code = ?,
                    updated_at = clock_timestamp()
                WHERE id = ?
                """,
                next,
                result.state(),
                Timestamp.from(result.createdAt()),
                result.paidAt() == null
                        ? null
                        : Timestamp.from(result.paidAt()),
                result.state(),
                reason,
                target.id());

        if ("CANCELLED".equals(next)) {
            reconcileCancelled(target.id());

            if (analyticsHamyonEvents != null) {
                analyticsHamyonEvents.afterCommit(
                        target.id(),
                        EventType.PAYMENT_CANCELLED);
            }
        }

        if (!previous.equals(next)) {
            event(target.id(), "PROVIDER_STATUS_VERIFIED",
                    previous, next);
        }
    }

    private void reconcileCancelled(UUID id) {
        int resolved = jdbc.update("""
                UPDATE hamyon_v2_payments h
                SET reconciliation_required = FALSE,
                    failure_code = NULL,
                    updated_at = clock_timestamp()
                WHERE h.id = ?
                  AND h.state = 'CANCELLED'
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
                """, id);

        if (resolved == 1) {
            event(id, "CANCEL_RECONCILED",
                    "CANCELLED", "CANCELLED");
        }
    }

    private void recordFailure(UUID id, String code) {

        jdbc.update("""
                UPDATE hamyon_v2_payments
                SET failure_code = CASE
    WHEN failure_code = 'LEGACY_IMPORT_PENDING'
    THEN failure_code
    ELSE ?
END,
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND state IN (
                      'PENDING', 'EXPIRED', 'UNKNOWN', 'REVIEW'
                  )
                  AND (provider_status IS DISTINCT FROM 'paid' OR failure_code = 'LEGACY_IMPORT_PENDING')
                """, code, id);
    }

    private void event(
            UUID id,
            String type,
            String previous,
            String next) {

        jdbc.update("""
                INSERT INTO hamyon_v2_events (
                    payment_id, event_type,
                    previous_state, new_state
                )
                VALUES (?, ?, ?, ?)
                """, id, type, previous, next);
    }

    private record Target(
            UUID id,
            String shopId,
            BigDecimal amount,
            String paymentId,
            Instant expiresAt) {}
}
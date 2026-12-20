package uz.osonmarket.payment;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** Retry permission never releases a financial or destination/amount hold. */
public final class HamyonRetryPolicy {
    private HamyonRetryPolicy() {}

    // Only identity-validated Status API cancellation qualifies. Paid evidence wins.
    public static final String VERIFIED_CANCEL = """
            h.retry_closed_at IS NOT NULL
            AND hamyon_v2_verified_cancel(h.state, h.provider_status,
                h.provider_payment_id, h.provider_created_at, h.cancelled_at,
                h.provider_paid_at, h.confirmed_at, h.failure_code)
            AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.hamyon_attempt_id = h.id)
            AND NOT EXISTS (SELECT 1 FROM payment_transactions t WHERE t.hamyon_attempt_id = h.id)
            """;

    public static boolean schemaReady(JdbcTemplate jdbc) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT to_regprocedure('hamyon_v2_queue_block_reason(uuid)') IS NOT NULL",
                Boolean.class));
    }

    public static boolean canRestart(JdbcTemplate jdbc, UUID id) {
        if (!schemaReady(jdbc)) {
            return false;
        }
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM hamyon_v2_payments h
                WHERE h.id = ? AND (
                    (h.state IN ('LEFT', 'FAILED') AND NOT h.reconciliation_required
                     AND h.provider_payment_id IS NULL AND h.provider_paid_at IS NULL
                     AND h.confirmed_at IS NULL)
                    OR (
                    h.state = 'CANCELLED'
                    AND h.failure_code = 'WAIT_TIMEOUT'
                    AND h.reconciliation_required IS FALSE
                    AND h.provider_payment_id IS NULL
                    AND h.provider_status IS NULL
                    AND h.provider_created_at IS NULL
                    AND h.provider_paid_at IS NULL
                    AND h.complete_received_at IS NULL
                    AND h.confirmed_at IS NULL
                    AND h.retry_closed_at IS NULL
                    AND EXISTS (
                        SELECT 1 FROM hamyon_v2_events e
                        WHERE e.payment_id = h.id
                          AND e.event_type = 'WAIT_TIMEOUT'
                          AND e.previous_state = 'WAITING'
                          AND e.new_state = 'CANCELLED'
                    )
                    AND NOT EXISTS (
                        SELECT 1 FROM payments p
                        WHERE p.hamyon_attempt_id = h.id
                    )
                    AND NOT EXISTS (
                        SELECT 1 FROM payment_transactions t
                        WHERE t.hamyon_attempt_id = h.id
                    )
                    )
                    OR (
                """ + VERIFIED_CANCEL + """
                    )) AND NOT EXISTS (
                        SELECT 1 FROM hamyon_v2_payments b
                        WHERE b.order_id = h.order_id AND b.id <> h.id
                        AND (b.state IN ('WAITING','RESERVED','CREATING','PENDING',
                            'UNKNOWN','EXPIRED','PAID','REVIEW','CONFIRMED')
                            OR b.reconciliation_required)
                        AND (
                    """ + VERIFIED_CANCEL.replace("h.", "b.") + """
                        ) IS NOT TRUE
                    ))
                """, Boolean.class, id));
    }
}

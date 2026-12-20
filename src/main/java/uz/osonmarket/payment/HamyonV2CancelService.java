package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import uz.osonmarket.auth.api.AuthException;

@Service
public class HamyonV2CancelService {

    private final JdbcTemplate jdbc;
    private final HamyonApiClient client;
    private final HamyonV2ConfigurationService configuration;
    private final HamyonV2StatusService status;
    private final TransactionTemplate transaction;

    public HamyonV2CancelService(
            JdbcTemplate jdbc,
            HamyonApiClient client,
            HamyonV2ConfigurationService configuration,
            HamyonV2StatusService status,
            PlatformTransactionManager manager) {

        this.jdbc = jdbc;
        this.client = client;
        this.configuration = configuration;
        this.status = status;
        this.transaction = new TransactionTemplate(manager);
    }

    @Transactional(propagation = Propagation.NEVER)
    public void cancel(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        if (!configuration.enabled()) {
            throw error(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "configurationMissing");
        }

        Target target = transaction.execute(tx ->
                claim(owner, orderId, attemptId));

        if (target == null) {
            return;
        }

        HamyonApiClient.CancelResult result;

        try (var config = target.config()) {
            result = client.cancel(
                    target.paymentId(),
                    config.shopKey());
        } catch (RuntimeException failure) {

            recordObservation(
                    attemptId,
                    "MERCHANT_CANCEL_UNCERTAIN");

            throw error(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "attemptPending");
        }

        recordObservation(
                attemptId,
                result.paid()
                    ? "MERCHANT_CANCEL_PAID"
                    : "MERCHANT_CANCEL_ACCEPTED");

        // Never confirm an order using only the cancel response.
        // The existing authoritative status verifier is responsible
        // for checking provider identity, amount and timestamps.
        status.verify(attemptId);

        String current = jdbc.queryForObject("""
                SELECT state
                FROM hamyon_v2_payments
                WHERE id = ?
                  AND user_id = ?
                  AND order_id = ?
                """,
                String.class,
                attemptId, owner, orderId);

        if (result.paid()
                || "PAID".equals(current)
                || "CONFIRMED".equals(current)) {

            throw error(
                    HttpStatus.CONFLICT,
                    "alreadyPaid");
        }

        if (!result.cancelled()
                || !"CANCELLED".equals(current)
                || !HamyonRetryPolicy.canRestart(jdbc, attemptId)) {
            throw error(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "attemptPending");
        }
    }

    private Target claim(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        // HAMYON-CANCEL-04.2
        // Shared transaction lock with webhook and FIFO.
        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        var row = jdbc.query("""
                SELECT state,
                       provider_payment_id,
                       provider_status,
                       shop_id,
                       amount
                FROM hamyon_v2_payments
                WHERE id = ?
                  AND user_id = ?
                  AND order_id = ?
                """,
                (rs, n) -> new PaymentRow(
                        rs.getString("state"),
                        rs.getString("provider_payment_id"),
                        rs.getString("provider_status"),
                        rs.getString("shop_id"),
                        rs.getBigDecimal("amount")),
                attemptId, owner, orderId)
                .stream()
                .findFirst()
                .orElseThrow(() -> error(
                        HttpStatus.NOT_FOUND,
                        "attemptPending"));

        if ("PAID".equals(row.state())
                || "CONFIRMED".equals(row.state())
                || "paid".equals(row.providerStatus())) {

            throw error(
                    HttpStatus.CONFLICT,
                    "alreadyPaid");
        }

        if ("CANCELLED".equals(row.state())
                || "LEFT".equals(row.state())
                || "FAILED".equals(row.state())) {

            return null;
        }

        if (!"PENDING".equals(row.state())
                || row.paymentId() == null) {

            throw error(
                    HttpStatus.CONFLICT,
                    "attemptPending");
        }

        var config = configuration.load(row.amount());

        boolean transferred = false;

        try {
            if (!row.shopId().equals(config.shopId())) {
                throw error(
                        HttpStatus.CONFLICT,
                        "configurationMissing");
            }

            int changed = jdbc.update("""
                    UPDATE hamyon_v2_payments
                    SET state = 'REVIEW',
                        reconciliation_required = TRUE,
                        failure_code = 'MERCHANT_CANCEL_REQUESTED',
                        updated_at = clock_timestamp()
                    WHERE id = ?
                      AND user_id = ?
                      AND order_id = ?
                      AND state = 'PENDING'
                      AND provider_payment_id = ?
                      AND provider_status IS DISTINCT FROM 'paid'
                      AND provider_paid_at IS NULL
                      AND expires_at > clock_timestamp()
                      AND NOT EXISTS (
                          SELECT 1
                          FROM hamyon_v2_events e
                          WHERE e.payment_id = ?
                            AND e.event_type =
                                'MERCHANT_CANCEL_REQUESTED'
                      )
                    """,
                    attemptId,
                    owner,
                    orderId,
                    row.paymentId(),
                    attemptId);

            if (changed != 1) {
                throw error(
                        HttpStatus.CONFLICT,
                        "attemptPending");
            }

            jdbc.update("""
                    INSERT INTO hamyon_v2_events (
                        payment_id,
                        event_type,
                        previous_state,
                        new_state
                    )
                    VALUES (
                        ?,
                        'MERCHANT_CANCEL_REQUESTED',
                        'PENDING',
                        'REVIEW'
                    )
                    """, attemptId);

            transferred = true;

            return new Target(
                    row.paymentId(),
                    config);

        } finally {
            if (!transferred) {
                config.close();
            }
        }
    }

    private void recordObservation(
            UUID attemptId,
            String eventType) {

        transaction.executeWithoutResult(tx ->
                jdbc.update("""
                        INSERT INTO hamyon_v2_events (
                            payment_id,
                            event_type,
                            previous_state,
                            new_state
                        )
                        SELECT id, ?, state, state
                        FROM hamyon_v2_payments
                        WHERE id = ?
                        """,
                        eventType, attemptId));
    }

    private static AuthException error(
            HttpStatus status,
            String code) {

        return new AuthException(
                status,
                "payment.hamyon.create." + code);
    }

    private record PaymentRow(
            String state,
            String paymentId,
            String providerStatus,
            String shopId,
            BigDecimal amount) {
    }

    private record Target(
            String paymentId,
            HamyonV2ConfigurationService.Configuration config) {

        @Override
        public String toString() {
            return "HamyonV2CancelTarget";
        }
    }
}
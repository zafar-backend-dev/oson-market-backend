package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import uz.osonmarket.auth.api.AuthException;

@Service
class HamyonPaymentStatusService {
    private final HamyonApiClient client;
    private final JdbcTemplate jdbc;
    private final PaymentPreparationService preparation;
    private final TransactionTemplate transactions;
    private final int pollSeconds;
    private final int spacingSeconds;

    HamyonPaymentStatusService(HamyonApiClient client, JdbcTemplate jdbc, PaymentPreparationService preparation,
                              PlatformTransactionManager manager,
                              @Value("${app.hamyon.status.poll-seconds:30}") int pollSeconds,
                              @Value("${app.hamyon.status.min-spacing-seconds:15}") int spacingSeconds) {
        this.client = client;
        this.jdbc = jdbc;
        this.preparation = preparation;
        this.transactions = new TransactionTemplate(manager);
        this.pollSeconds = Math.max(15, pollSeconds);
        this.spacingSeconds = Math.max(15, spacingSeconds);
    }

    @Scheduled(fixedDelayString = "${app.hamyon.status.scheduler-ms:5000}")
    public void tick() {
        verifyDue(null);
    }

    void verifyDue(UUID attemptId) {
        Poll poll = transactions.execute(tx -> claim(attemptId));
        if (poll == null) return;

        HamyonApiClient.Status status;
        try {
            status = client.status(poll.paymentId());
        } catch (HamyonApiClient.StatusFailure failure) {
            boolean limited = "rateLimited".equals(failure.getMessage());
            retryOrReview(poll, failure.getMessage(), failure.retryAfterSeconds(), limited);
            return;
        } catch (AuthException failure) {
            String reason = "payment.hamyon.create.timeout".equals(failure.code()) ? "statusTimeout" : "networkUnavailable";
            retryOrReview(poll, reason, 0, false);
            return;
        }
        if (!matches(poll, status)) {
            if (matchesIdentity(poll, status)) {
                retryOrReview(poll, "statusAmountMismatch", -1, false, amountReviewReason(poll.amount(), status.amount()));
            } else {
                retryOrReview(poll, "statusMismatch", -1, false);
            }
            return;
        }
        apply(poll, status);
    }

    private Poll claim(UUID attemptId) {
        // Share the provider quota across all instances. Both locks are released before HTTP.
        boolean slot = !jdbc.queryForList("""
                SELECT id FROM electronic_payment_settings
                WHERE id = 1 AND next_status_http_at <= clock_timestamp()
                FOR UPDATE SKIP LOCKED
                """).isEmpty();
        if (!slot) return null;
        var result = jdbc.query("""
                SELECT id, provider_payment_id, provider_order_id, shop_id, amount, expires_at,
                       provider_created_at, status_failures, clock_timestamp() AS polled_at
                FROM hamyon_payment_attempts
                WHERE provider_payment_id IS NOT NULL AND state IN ('OPEN','REVIEW') AND NOT status_poll_stopped
                  AND next_status_poll_at <= clock_timestamp()
                  AND (status_poll_until IS NULL OR status_poll_until <= clock_timestamp())
                """ + (attemptId == null ? "" : " AND id = ?\n") + """
                ORDER BY status_webhook_due DESC, next_status_poll_at, queue_seq LIMIT 1
                FOR UPDATE SKIP LOCKED
                """, (rs, row) -> {
                    Timestamp created = rs.getTimestamp("provider_created_at");
                    return new Poll(rs.getObject("id", UUID.class), UUID.randomUUID(), rs.getString("provider_payment_id"),
                            rs.getObject("provider_order_id", UUID.class), rs.getString("shop_id"), rs.getBigDecimal("amount"),
                            rs.getTimestamp("expires_at").toInstant(), rs.getInt("status_failures"),
                            created == null ? null : created.toInstant(), rs.getTimestamp("polled_at").toInstant());
                }, attemptId == null ? new Object[0] : new Object[] {attemptId});
        if (result.isEmpty()) return null;
        Poll poll = result.get(0);
        jdbc.update("""
                UPDATE electronic_payment_settings
                SET next_status_http_at = clock_timestamp() + ? * interval '1 second' WHERE id = 1
                """, spacingSeconds);
        jdbc.update("""
                UPDATE hamyon_payment_attempts
                SET status_poll_token = ?, status_poll_until = clock_timestamp() + interval '30 seconds',
                    status_webhook_due = false
                WHERE id = ?
                """, poll.token(), poll.id());
        return poll;
    }

    static boolean matches(Poll poll, HamyonApiClient.Status status) {
        return matchesIdentity(poll, status) && poll.amount().compareTo(status.amount()) == 0;
    }

    static String amountReviewReason(BigDecimal expected, BigDecimal reported) {
        if (reported.signum() <= 0) return "WRONG_AMOUNT";
        return expected.compareTo(reported) > 0 ? "UNDERPAID" : "OVERPAID";
    }

    private static boolean matchesIdentity(Poll poll, HamyonApiClient.Status status) {
        return poll.paymentId().equals(status.paymentId()) && poll.orderId().toString().equals(status.orderId())
                && poll.shopId().equals(status.shopId())
                && (poll.providerCreatedAt() == null || poll.providerCreatedAt().equals(status.createdAt()))
                && !status.createdAt().isAfter(poll.polledAt().plusSeconds(30))
                && (status.paidAt() == null || !status.paidAt().isAfter(poll.polledAt().plusSeconds(30)));
    }

    private void apply(Poll poll, HamyonApiClient.Status status) {
        boolean terminal = !"pending".equals(status.state());
        String reviewReason = status.paidAt() != null && !status.paidAt().isBefore(poll.expiresAt())
                ? "LATE" : "UNATTRIBUTED";
        jdbc.update("""
                UPDATE hamyon_payment_attempts
                SET provider_status = ?, provider_created_at = ?, provider_paid_at = ?, status_problem = NULL,
                    provider_cancelled_at = CASE WHEN ? = 'cancel'
                        THEN COALESCE(provider_cancelled_at, clock_timestamp())
                        ELSE NULL END,
                    status_failures = 0, status_poll_stopped = ?, status_poll_token = NULL, status_poll_until = NULL,
                    next_status_poll_at = CASE WHEN status_webhook_due THEN clock_timestamp()
                        ELSE clock_timestamp() + ? * interval '1 second' END,
                    status_webhook_due = CASE WHEN ? THEN false ELSE status_webhook_due END,
                    state = CASE WHEN ? OR expires_at <= clock_timestamp() THEN 'REVIEW' ELSE state END,
                    review_reason = CASE
                        WHEN ? AND (review_reason IS NULL OR review_reason IN ('EXPIRED','UNKNOWN','UNATTRIBUTED','TIMEOUT')) THEN ?
                        WHEN expires_at <= clock_timestamp() AND review_reason IS NULL THEN 'EXPIRED'
                        ELSE review_reason END
                WHERE id = ? AND status_poll_token = ? AND state IN ('OPEN','REVIEW') AND NOT status_poll_stopped
                """, status.state(), Timestamp.from(status.createdAt()),
                status.paidAt() == null ? null : Timestamp.from(status.paidAt()), status.state(), terminal, pollSeconds,
                terminal, terminal, terminal, reviewReason, poll.id(), poll.token());
    }

    private void retryOrReview(Poll poll, String reason, long retryAfter, boolean limited) {
        retryOrReview(poll, reason, retryAfter, limited, "UNATTRIBUTED");
    }

    private void retryOrReview(Poll poll, String reason, long retryAfter, boolean limited, String reviewReason) {
        boolean retry = retryAfter >= 0;
        long delay = Math.max(Math.min(3600L, (long) pollSeconds << Math.min(poll.failures(), 6)), retryAfter);
        // An exceptionally long Retry-After disables practical polling instead of risking timestamp overflow.
        delay = Math.min(delay, 31_536_000_000L);
        long retryDelay = delay;
        transactions.executeWithoutResult(tx -> {
            if (limited) {
                jdbc.update("""
                        UPDATE electronic_payment_settings SET next_status_http_at = GREATEST(next_status_http_at,
                            clock_timestamp() + ? * interval '1 second') WHERE id = 1
                        """, retryDelay);
            }
            jdbc.update("""
                    UPDATE hamyon_payment_attempts
                    SET status_problem = ?, status_failures = LEAST(status_failures, 30) + 1,
                        next_status_poll_at = clock_timestamp() + ? * interval '1 second',
                        status_poll_token = NULL, status_poll_until = NULL, status_poll_stopped = ?,
                        status_webhook_due = false,
                        state = CASE WHEN ? OR expires_at <= clock_timestamp() THEN 'REVIEW' ELSE state END,
                        review_reason = CASE WHEN ? AND (review_reason IS NULL
                            OR review_reason IN ('EXPIRED','UNKNOWN','UNATTRIBUTED','TIMEOUT')) THEN ?
                            WHEN expires_at <= clock_timestamp() THEN COALESCE(review_reason,'EXPIRED')
                            ELSE review_reason END
                    WHERE id = ? AND status_poll_token = ? AND state IN ('OPEN','REVIEW') AND NOT status_poll_stopped
                    """, reason, retryDelay, !retry, !retry, !retry, reviewReason, poll.id(), poll.token());
        });
    }

    @Transactional
    public void cancel(UUID owner, UUID orderId, UUID attemptId) {
        preparation.ownedOrder(owner, orderId, true);
        var states = jdbc.query("""
                SELECT (state = 'CONFIRMED' OR COALESCE(provider_status = 'paid', false))
                FROM hamyon_payment_attempts WHERE user_id = ? AND order_id = ? AND id = ? FOR UPDATE
                """, (rs, row) -> rs.getBoolean(1), owner, orderId, attemptId);
        if (states.isEmpty()) throw HamyonApiClient.error(HttpStatus.NOT_FOUND, "queueNotFound");
        if (states.get(0)) throw HamyonApiClient.error(HttpStatus.CONFLICT, "alreadyPaid");
        // The public provider docs do not specify the request and response contract for cancel.
        throw HamyonApiClient.error(HttpStatus.SERVICE_UNAVAILABLE, "cancelContractUnavailable");
    }

    record Poll(UUID id, UUID token, String paymentId, UUID orderId, String shopId, BigDecimal amount,
                Instant expiresAt, int failures, Instant providerCreatedAt, Instant polledAt) {}
}

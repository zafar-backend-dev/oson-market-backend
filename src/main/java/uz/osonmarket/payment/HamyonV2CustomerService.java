package uz.osonmarket.payment;

import uz.osonmarket.analytics.consent.AnalyticsHamyonEvents;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.payment.hamyon.model.HamyonPayment;
import uz.osonmarket.payment.hamyon.repository.HamyonPaymentRepository;
import uz.osonmarket.payment.hamyon.service.HamyonRequestService;

@Service
public class HamyonV2CustomerService {

    @Autowired
    private HamyonV2CancelService cancellation;

    @Autowired
    private AnalyticsHamyonEvents analyticsHamyonEvents;

    private final JdbcTemplate jdbc;
    private final HamyonPaymentRepository repository;
    private final HamyonRequestService requests;
    private final HamyonV2ConfigurationService configuration;

    public HamyonV2CustomerService(
            JdbcTemplate jdbc,
            HamyonPaymentRepository repository,
            HamyonRequestService requests,
            HamyonV2ConfigurationService configuration) {

        this.jdbc = jdbc;
        this.repository = repository;
        this.requests = requests;
        this.configuration = configuration;
    }

    @Transactional
    public View request(
            UUID owner,
            UUID orderId,
            UUID key) {

        requireEnabled();

        return view(requests.request(
                owner, orderId, key, null));
    }

    @Transactional(readOnly = true)
    public View status(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        return view(owned(
                owner, orderId, attemptId));
    }

    @Transactional
    public View leave(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        requireEnabled();

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        var payment = owned(
                owner, orderId, attemptId);

        String previous = payment.state().name();

        if ("LEFT".equals(previous)) {
            return view(payment);
        }

        if (!"WAITING".equals(previous)
                && !"RESERVED".equals(previous)) {

            throw error(
                    HttpStatus.CONFLICT,
                    "attemptPending");
        }

        int changed = jdbc.update("""
                UPDATE hamyon_v2_payments
                SET state = 'LEFT',
                    reserved_until = NULL,
                    reconciliation_required = FALSE,
                    failure_code = 'CUSTOMER_LEFT',
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND order_id = ?
                  AND user_id = ?
                  AND state IN ('WAITING', 'RESERVED')
                  AND provider_payment_id IS NULL
                  AND NOT reconciliation_required
                """, attemptId, orderId, owner);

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
                VALUES (?, 'CUSTOMER_LEFT', ?, 'LEFT')
                """, attemptId, previous);

        repository.advanceQueue();

        if (analyticsHamyonEvents != null) {
            analyticsHamyonEvents.afterCommit(
                    attemptId,
                    EventType.PAYMENT_CANCELLED);
        }

        return view(owned(
                owner, orderId, attemptId));
    }

    @Transactional(
            propagation = org.springframework.transaction.annotation.Propagation.NEVER)
    public void cancel(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        cancellation.cancel(
                owner,
                orderId,
                attemptId);
    }



    private HamyonPayment owned(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        return repository.findOwned(
                attemptId, orderId, owner)
                .orElseThrow(() -> error(
                        HttpStatus.NOT_FOUND,
                        "attemptPending"));
    }

    private View view(HamyonPayment payment) {

        Instant now = jdbc.queryForObject(
                "SELECT clock_timestamp()",
                (rs, row) ->
                        rs.getTimestamp(1).toInstant());

        String state = payment.state().name();

        long remaining = seconds(
                now, payment.expiresAt());

        boolean canPay = switch (payment.state()) {

            case RESERVED ->
                    seconds(now, payment.reservedUntil()) > 0;

            case PENDING -> remaining > 0;

            default -> false;
        };

        Integer position = null;

        if ("WAITING".equals(state)) {

            position = jdbc.queryForObject("""
                    SELECT (
                        1 + COUNT(*)
                    )::integer
                    FROM hamyon_v2_payments
                    WHERE state = 'WAITING'
                      AND queue_seq < ?
                      AND amount = ?
                      AND (
                          shop_id = ?
                          OR destination_account_id = ?
                      )
                    """,
                    Integer.class,
                    payment.queueSequence(),
                    payment.amount(),
                    payment.shopId(),
                    payment.destinationAccountId());
        }

        Instant confirmedAt = jdbc.queryForObject("""
                SELECT confirmed_at
                FROM hamyon_v2_payments
                WHERE id = ?
                """,
                (rs, row) -> {
                    var value = rs.getTimestamp(1);
                    return value == null
                            ? null : value.toInstant();
                },
                payment.id());

        boolean canRestart = HamyonRetryPolicy.canRestart(jdbc, payment.id());

        String blockedReason = switch (payment.state()) {

            case WAITING -> "waitingForTurn";

            case CREATING, UNKNOWN, REVIEW,
                 PAID, EXPIRED -> "awaitingVerification";

            case CONFIRMED, CANCELLED,
                 LEFT, FAILED -> "attemptClosed";

            case RESERVED -> canPay
                    ? null : "reservationExpired";

            case PENDING -> canPay
                    ? null : "awaitingVerification";
        };

        String queueBlockReason = null;
        if ("WAITING".equals(state)) {
            queueBlockReason = jdbc.queryForObject(
                    "SELECT hamyon_v2_queue_block_reason(?)", String.class, payment.id());
            if (queueBlockReason != null && !"waitingForTurn".equals(queueBlockReason)
                    && !"activePaymentSameAmount".equals(queueBlockReason)) {
                blockedReason = "inactive".equals(queueBlockReason)
                        ? "inactive" : "awaitingVerification";
                position = null; // Financial holds are not ordinary FIFO positions.
            }
        }

        return new View(
                payment.id(),
                "PENDING".equals(state) ? "OPEN" : state,
                position,
                null,
                remaining,
                now,
                payment.reservedUntil(),
                canPay,
                blockedReason,
                confirmedAt,
                payment.expiresAt(),
                canRestart,
                queueBlockReason);
    }

    private static long seconds(
            Instant now, Instant deadline) {

        if (deadline == null) {
            return 0;
        }

        return Math.max(
                0, Duration.between(now, deadline).toSeconds());
    }

    private void requireEnabled() {

        if (!configuration.enabled()) {
            throw error(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "configurationMissing");
        }
    }

    private static AuthException error(
            HttpStatus status, String code) {

        return new AuthException(
                status,
                "payment.hamyon.create." + code);
    }

    public record View(
            UUID attemptId,
            String state,
            Integer queuePosition,
            Long estimatedWaitSeconds,
            long activeRemainingSeconds,
            Instant serverTime,
            Instant reservedUntil,
            boolean canPay,
            String blockedReason,
            Instant confirmedAt,
            Instant expiresAt,
            boolean canRestart,
            String queueBlockReason) {}
}
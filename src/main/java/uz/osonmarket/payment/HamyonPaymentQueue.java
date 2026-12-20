package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static uz.osonmarket.payment.HamyonApiClient.error;

@Service
class HamyonPaymentQueue {
    private static final String CONFLICTING = """
            amount = ? AND (shop_id = ? OR destination_account_id = ? OR bank_card_id = ?)
            """;
    private final JdbcTemplate jdbc;

    HamyonPaymentQueue(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void tick() {
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM electronic_payment_settings WHERE id = 1 AND active_system = 'HAMYON_API')
                """, Boolean.class))) advance();
    }

    void advance() {
        jdbc.query("SELECT advance_hamyon_queue()", rs -> null);
    }

    List<Review> adminReviews(long after, int limit) {
        return jdbc.query("""
                SELECT a.queue_seq, a.id, a.order_id, a.amount, a.currency, a.state,
                       a.review_reason, a.provider_status, a.status_problem, o.order_number, a.created_at, a.updated_at
                FROM hamyon_payment_attempts a JOIN orders o ON o.id = a.order_id
                WHERE a.queue_seq > ? AND NOT o.reviewer_test_order
                  AND a.state IN ('REVIEW','UNKNOWN','CREATING')
                  AND (a.state <> 'CREATING' OR a.created_at <= clock_timestamp() - interval '30 seconds')
                ORDER BY a.queue_seq LIMIT ?
                """, (rs, row) -> new Review(rs.getLong("queue_seq"), rs.getObject("id", UUID.class),
                        rs.getObject("order_id", UUID.class), rs.getBigDecimal("amount"), rs.getString("currency"),
                        rs.getString("state"), rs.getString("review_reason"), rs.getString("provider_status"),
                        rs.getString("status_problem"), rs.getString("order_number"),
                        time(rs, "created_at"), time(rs, "updated_at")), after, limit);
    }

    Attempt find(UUID userId, UUID orderId, UUID key) {
        return jdbc.query("""
                SELECT * FROM hamyon_payment_attempts WHERE user_id = ? AND order_id = ? AND idempotency_key = ?
                """, HamyonPaymentQueue::map, userId, orderId, key).stream().findFirst().orElse(null);
    }

    Attempt findById(UUID userId, UUID orderId, UUID id) {
        return jdbc.query("""
                SELECT * FROM hamyon_payment_attempts WHERE user_id = ? AND order_id = ? AND id = ?
                """, HamyonPaymentQueue::map, userId, orderId, id).stream().findFirst()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "queueNotFound"));
    }

    Attempt existing(UUID userId, UUID orderId) {
        return jdbc.query("""
                SELECT * FROM hamyon_payment_attempts WHERE user_id = ? AND order_id = ?
                    AND state IN ('WAITING','RESERVED','CREATING','UNKNOWN','OPEN','REVIEW')
                ORDER BY queue_seq LIMIT 1
                """, HamyonPaymentQueue::map, userId, orderId).stream().findFirst().orElse(null);
    }

    void insert(UUID userId, UUID orderId, UUID key, String shopId, PaymentBankCard card,
                BigDecimal amount, PaymentMethodCode provider) {
        jdbc.update("""
                INSERT INTO hamyon_payment_attempts
                    (id, user_id, order_id, idempotency_key, shop_id, bank_card_id, destination_account_id, amount, currency, provider)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'UZS', ?)
                """, UUID.randomUUID(), userId, orderId, key, shopId, card.id, card.destinationAccountId, amount, provider.name());
    }

    void end(UUID id, boolean invalid) {
        jdbc.update("""
                UPDATE hamyon_payment_attempts SET state = ?, queue_end_reason = ?, reserved_until = NULL
                WHERE id = ? AND state IN ('WAITING','RESERVED')
                """, invalid ? "INVALID" : "LEFT", invalid ? "orderUnavailable" : "queueLeft", id);
    }

    boolean claim(UUID id) {
        return jdbc.update("""
                UPDATE hamyon_payment_attempts SET state = 'CREATING', reserved_until = NULL
                WHERE id = ? AND state = 'RESERVED' AND reserved_until > clock_timestamp()
                """, id) == 1;
    }

    @Transactional
    public void markForReview(UUID attemptId, ReviewReason reason) {
        jdbc.query("SELECT id FROM electronic_payment_settings WHERE id = 1 FOR UPDATE", rs -> null);
        if (jdbc.update("""
                UPDATE hamyon_payment_attempts SET state = 'REVIEW', review_reason = ?
                WHERE id = ? AND state IN ('CREATING','UNKNOWN','OPEN','REVIEW')
                """, reason.name(), attemptId) != 1) {
            throw error(HttpStatus.CONFLICT, "attemptPending");
        }
    }

    View view(Attempt attempt, boolean enabled) {
        Instant now = jdbc.queryForObject("SELECT clock_timestamp()", Timestamp.class).toInstant();
        if (attempt == null) throw error(HttpStatus.NOT_FOUND, "queueNotFound");
        String state = attempt.state();
        if (!enabled && ("WAITING".equals(state) || "RESERVED".equals(state) || "OPEN".equals(state))) {
            return new View(attempt.id(), state, null, null, null, now, attempt.reservedUntil(), false, "inactive", null, attempt.expiresAt(), false);
        }
        if ("WAITING".equals(state)) {
            List<Attempt> blockers = jdbc.query("""
                    SELECT * FROM hamyon_payment_attempts WHERE
                    """ + CONFLICTING + """
                      AND (state IN ('RESERVED','CREATING','UNKNOWN','OPEN','REVIEW')
                        OR (state = 'WAITING' AND queue_seq < ?))
                    """, HamyonPaymentQueue::map, attempt.amount(), attempt.shopId(), attempt.destination(),
                    attempt.cardId(), attempt.sequence());
            long position = 1 + blockers.stream().filter(row -> "WAITING".equals(row.state())).count();
            Long remaining = blockers.stream().filter(row -> "OPEN".equals(row.state()))
                    .map(row -> secondsLeft(now, row.expiresAt())).max(Long::compareTo).orElse(null);
            boolean unverified = blockers.stream().anyMatch(row -> "UNKNOWN".equals(row.state()) || "REVIEW".equals(row.state())
                    || "CREATING".equals(row.state()) || ("OPEN".equals(row.state()) && secondsLeft(now, row.expiresAt()) == 0));
            Long estimate = blockers.size() == 1 && !unverified && position == 1 ? remaining : null;
            return new View(attempt.id(), state, position, estimate, remaining, now, null, false,
                    unverified ? "awaitingVerification" : estimate != null ? "providerWindowEstimate" : "waitingForTurn", null, null, false);
        }
        Long remaining = "OPEN".equals(state) ? secondsLeft(now, attempt.expiresAt()) : null;
        boolean canPay = ("RESERVED".equals(state) && attempt.reservedUntil().isAfter(now))
                || (remaining != null && remaining > 0);
        String reason = canPay ? null : switch (state) {
            case "LEFT", "INVALID" -> attempt.queueEndReason();
            case "CONFIRMED", "RELEASED" -> "attemptClosed";
            case "RESERVED" -> "reservationExpired";
            default -> "awaitingVerification";
        };
        return new View(attempt.id(), state, null, null, remaining, now, attempt.reservedUntil(), canPay, reason,
                attempt.confirmedAt(), attempt.expiresAt(), enabled && restartable(state));
    }

    private static boolean restartable(String state) {
        // LEFT/INVALID cannot have reached the provider. RELEASED requires reconciliation evidence.
        return "LEFT".equals(state) || "INVALID".equals(state) || "RELEASED".equals(state);
    }

    private static long secondsLeft(Instant now, Instant expires) {
        if (!expires.isAfter(now)) return 0;
        Duration remaining = Duration.between(now, expires);
        return remaining.getSeconds() + (remaining.getNano() == 0 ? 0 : 1);
    }

    private static Attempt map(ResultSet rs, int row) throws SQLException {
        return new Attempt(rs.getObject("id", UUID.class), rs.getObject("provider_order_id", UUID.class),
                rs.getString("shop_id"), rs.getObject("bank_card_id", UUID.class),
                rs.getObject("destination_account_id", UUID.class), rs.getBigDecimal("amount"),
                PaymentMethodCode.valueOf(rs.getString("provider")), rs.getString("state"), rs.getLong("queue_seq"),
                time(rs, "expires_at"), time(rs, "reserved_until"), rs.getString("queue_end_reason"),
                time(rs, "confirmed_at"));
    }

    private static Instant time(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    enum ReviewReason { EXPIRED, LATE, UNDERPAID, OVERPAID, WRONG_AMOUNT, DUPLICATE, TIMEOUT, UNATTRIBUTED, UNKNOWN }

    record Review(long cursor, UUID attemptId, UUID orderId, BigDecimal amount, String currency,
                  String state, String reason, String providerStatus, String statusProblem,
                  String orderNumber, Instant createdAt, Instant updatedAt) {
        @com.fasterxml.jackson.annotation.JsonProperty("amountDecimal")
        public String amountDecimal() {
            return amount.toPlainString();
        }
    }

    record Attempt(UUID id, UUID providerOrderId, String shopId, UUID cardId, UUID destination,
                   BigDecimal amount, PaymentMethodCode provider, String state, long sequence,
                   Instant expiresAt, Instant reservedUntil, String queueEndReason, Instant confirmedAt) {}

    // estimatedWaitSeconds signals time until the current provider window ends, subject to verification.
    record View(UUID attemptId, String state, Long queuePosition, Long estimatedWaitSeconds,
                Long activeRemainingSeconds, Instant serverTime, Instant reservedUntil,
                boolean canPay, String blockedReason, Instant confirmedAt, Instant expiresAt, boolean canRestart) {}
}

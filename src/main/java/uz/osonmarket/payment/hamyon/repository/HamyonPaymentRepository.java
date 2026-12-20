package uz.osonmarket.payment.hamyon.repository;

import uz.osonmarket.analytics.consent.AnalyticsHamyonEvents;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import uz.osonmarket.payment.hamyon.model.HamyonPayment;
import uz.osonmarket.payment.hamyon.model.HamyonPaymentState;
import uz.osonmarket.payment.hamyon.service.HamyonLifecycle;

@Repository
public class HamyonPaymentRepository {

    @Autowired
    private AnalyticsHamyonEvents analyticsHamyonEvents;

    private final JdbcTemplate jdbc;

    public HamyonPaymentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Optional<HamyonPayment> findOwned(
            UUID id, UUID orderId, UUID userId) {

        return jdbc.query("""
                SELECT *
                FROM hamyon_v2_payments
                WHERE id = ?
                  AND order_id = ?
                  AND user_id = ?
                """, this::map, id, orderId, userId)
                .stream().findFirst();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<HamyonPayment> lock(UUID id) {

        return jdbc.query("""
                SELECT *
                FROM hamyon_v2_payments
                WHERE id = ?
                FOR UPDATE
                """, this::map, id)
                .stream().findFirst();
    }

    @Transactional(readOnly = true)
    public Optional<HamyonPayment> findByIdempotency(
            UUID orderId, UUID userId, UUID key) {

        return jdbc.query("""
                SELECT *
                FROM hamyon_v2_payments
                WHERE order_id = ?
                  AND user_id = ?
                  AND idempotency_key = ?
                """, this::map, orderId, userId, key)
                .stream().findFirst();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean claimCreation(
            UUID id, UUID orderId, UUID userId, UUID cardId) {

        int changed = jdbc.update("""
                UPDATE hamyon_v2_payments
                SET state = 'CREATING',
                    reserved_until = NULL,
                    reconciliation_required = TRUE,
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND order_id = ?
                  AND user_id = ?
                  AND bank_card_id = ? AND state = 'RESERVED'
                  AND reserved_until > clock_timestamp()
                """, id, orderId, userId, cardId);

        if (changed == 1) {
            event(id, "CREATE_CLAIMED",
                    HamyonPaymentState.RESERVED,
                    HamyonPaymentState.CREATING);
        }

        return changed == 1;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean transition(
            UUID id,
            HamyonPaymentState expected,
            HamyonPaymentState target) {

        HamyonLifecycle.requireTransition(expected, target);

        if (target != HamyonPaymentState.UNKNOWN
                && target != HamyonPaymentState.REVIEW) {
            throw new IllegalArgumentException(
                    "Dedicated transition required");
        }

        if (expected == target) {
            return false;
        }

        int changed = jdbc.update("""
                UPDATE hamyon_v2_payments
                SET state = ?,
                    reserved_until = NULL,
                    reconciliation_required = TRUE,
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND state = ?
                """, target.name(), id, expected.name());

        if (changed == 1) {
            event(id, "STATE_CHANGED", expected, target);
        }

        return changed == 1;
    }

    // HAMYON RECOVERY 1.5.2
    // Only call when non-dispatch has been conclusively established.
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean failBeforeDispatch(UUID id) {

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        int changed = jdbc.update("""
                UPDATE hamyon_v2_payments
                SET state = 'FAILED',
                    reserved_until = NULL,
                    reconciliation_required = FALSE,
                    failure_code = 'REQUEST_NOT_DISPATCHED',
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND state = 'CREATING'
                  AND provider_payment_id IS NULL
                  AND provider_status IS NULL
                  AND provider_paid_at IS NULL
                  AND confirmed_at IS NULL
                """, id);

        if (changed != 1) {
            return false;
        }

        event(id, "REQUEST_NOT_DISPATCHED",
                HamyonPaymentState.CREATING,
                HamyonPaymentState.FAILED);

        advanceQueue();

        if (analyticsHamyonEvents != null) {
            analyticsHamyonEvents.afterCommit(
                    id,
                    EventType.PAYMENT_FAILED);
        }

        return true;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public int advanceQueue() {
        Integer result = jdbc.queryForObject(
                "SELECT advance_hamyon_v2_queue()",
                Integer.class);

        return result == null ? 0 : result;
    }

    private void event(
            UUID id,
            String type,
            HamyonPaymentState previous,
            HamyonPaymentState next) {

        jdbc.update("""
                INSERT INTO hamyon_v2_events (
                    payment_id,
                    event_type,
                    previous_state,
                    new_state
                )
                VALUES (?, ?, ?, ?)
                """,
                id,
                type,
                previous == null ? null : previous.name(),
                next.name());
    }

    private HamyonPayment map(
            ResultSet rs, int row) throws SQLException {

        return new HamyonPayment(
                rs.getObject("id", UUID.class),
                rs.getObject("order_id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getObject("idempotency_key", UUID.class),
                rs.getString("shop_id"),
                rs.getObject("destination_account_id", UUID.class),
                rs.getBigDecimal("amount"),
                rs.getString("currency"),
                rs.getLong("queue_seq"),
                HamyonPaymentState.valueOf(
                        rs.getString("state")),
                rs.getString("provider_payment_id"),
                rs.getString("provider_status"),
                instant(rs, "reserved_until"),
                instant(rs, "expires_at"),
                rs.getBoolean("reconciliation_required"),
                instant(rs, "created_at"),
                instant(rs, "updated_at"));
    }

    private static Instant instant(
            ResultSet rs, String column) throws SQLException {

        var value = rs.getTimestamp(column);

        return value == null ? null : value.toInstant();
    }
}
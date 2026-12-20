package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import uz.osonmarket.payment.hamyon.model.HamyonPaymentState;

@RestController
@RequestMapping("/api/admin/hamyon-v2")
public class AdminHamyonV2Controller {

    private final JdbcTemplate jdbc;

    public AdminHamyonV2Controller(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/overview")
    @Transactional(readOnly = true,
            isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<Overview> overview() {

        var result = jdbc.queryForObject("""
                SELECT
                    count(*) FILTER (
                        WHERE h.state = 'WAITING'
                    ) AS waiting,
                    count(*) FILTER (
                        WHERE h.state = 'RESERVED'
                    ) AS reserved,
                    count(*) FILTER (
                        WHERE h.state = 'CREATING'
                    ) AS creating,
                    count(*) FILTER (
                        WHERE h.state = 'PENDING'
                    ) AS pending,
                    count(*) FILTER (
                        WHERE h.state = 'PAID'
                    ) AS paid,
                    count(*) FILTER (
                        WHERE h.state = 'CONFIRMED'
                    ) AS confirmed,
                    count(*) FILTER (
                        WHERE h.state = 'CANCELLED'
                    ) AS cancelled,
                    count(*) FILTER (
                        WHERE h.state = 'EXPIRED'
                    ) AS expired,
                    count(*) FILTER (
                        WHERE h.state IN ('UNKNOWN', 'REVIEW')
                    ) AS review,
                    count(*) FILTER (
                        WHERE h.reconciliation_required
                          AND h.state NOT IN (
                              'CREATING', 'PENDING'
                          )
                    ) AS reconciliation,
                    COALESCE(sum(h.amount) FILTER (
                        WHERE h.state = 'CONFIRMED'
                    ), 0) AS confirmed_amount
                FROM hamyon_v2_payments h
                JOIN orders o ON o.id = h.order_id
                WHERE o.reviewer_test_order IS FALSE
                """, (rs, row) -> new Overview(
                    rs.getLong("waiting"),
                    rs.getLong("reserved"),
                    rs.getLong("creating"),
                    rs.getLong("pending"),
                    rs.getLong("paid"),
                    rs.getLong("confirmed"),
                    rs.getLong("cancelled"),
                    rs.getLong("expired"),
                    rs.getLong("review"),
                    rs.getLong("reconciliation"),
                    rs.getBigDecimal("confirmed_amount"),
                    "UZS"));

        return response(result);
    }

    @GetMapping("/attempts")
    @Transactional(readOnly = true,
            isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<AttemptPage> attempts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false)
                HamyonPaymentState state,
            @RequestParam(defaultValue = "false")
                boolean reviewOnly) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST);
        }

        String condition = """
                FROM hamyon_v2_payments h
                JOIN orders o ON o.id = h.order_id
                LEFT JOIN payment_bank_cards c
                    ON c.id = h.bank_card_id
                WHERE o.reviewer_test_order IS FALSE
                  AND (
                      CAST(? AS varchar) IS NULL
                      OR h.state = ?
                  )
                  AND (
                      NOT ?
                      OR h.state IN (
                          'UNKNOWN', 'REVIEW', 'EXPIRED'
                      )
                      OR (
                          h.reconciliation_required
                          AND h.state NOT IN (
                              'CREATING', 'PENDING'
                          )
                      )
                  )
                """;

        String filter = state == null
                ? null : state.name();

        long total = jdbc.queryForObject(
                "SELECT count(*) " + condition,
                Long.class, filter, filter, reviewOnly);

        var rows = jdbc.query("""
                SELECT h.id,
                       h.order_id,
                       o.order_number,
                       h.amount,
                       h.currency,
                       h.state,
                       h.provider_status,
                       h.provider_payment_id,
                       h.queue_seq,
                       h.reconciliation_required,
                       h.failure_code,
                       h.created_at,
                       h.updated_at,
                       h.expires_at,
                       h.provider_paid_at,
                       h.confirmed_at,
                       h.prepare_received_at,
                       h.complete_received_at,
                       c.bank_name,
                       CASE
                           WHEN c.pan_last4 ~ '^[0-9]{4}$'
                           THEN c.pan_last4
                       END AS card_last4
                """ + condition + """
                ORDER BY h.queue_seq DESC
                LIMIT ? OFFSET ?
                """, (rs, row) -> new Attempt(
                    rs.getObject("id", UUID.class),
                    rs.getObject("order_id", UUID.class),
                    rs.getString("order_number"),
                    rs.getBigDecimal("amount"),
                    rs.getString("currency"),
                    rs.getString("state"),
                    rs.getString("provider_status"),
                    rs.getString("provider_payment_id"),
                    rs.getLong("queue_seq"),
                    rs.getBoolean("reconciliation_required"),
                    rs.getString("failure_code"),
                    rs.getString("bank_name"),
                    rs.getString("card_last4"),
                    instant(rs, "created_at"),
                    instant(rs, "updated_at"),
                    instant(rs, "expires_at"),
                    instant(rs, "provider_paid_at"),
                    instant(rs, "confirmed_at"),
                    instant(rs, "prepare_received_at"),
                    instant(rs, "complete_received_at")),
                filter, filter, reviewOnly,
                size, (long) page * size);

        return response(new AttemptPage(
                rows, page, size, total));
    }

    @GetMapping("/attempts/{attemptId}/events")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Event>> events(
            @PathVariable UUID attemptId) {

        boolean exists = Boolean.TRUE.equals(
                jdbc.queryForObject("""
                        SELECT EXISTS (
                            SELECT 1
                            FROM hamyon_v2_payments h
                            JOIN orders o ON o.id = h.order_id
                            WHERE h.id = ?
                              AND o.reviewer_test_order IS FALSE
                        )
                        """, Boolean.class, attemptId));

        if (!exists) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND);
        }

        var rows = jdbc.query("""
                SELECT e.id,
                       e.event_type,
                       e.previous_state,
                       e.new_state,
                       e.created_at
                FROM hamyon_v2_events e
                WHERE e.payment_id = ?
                ORDER BY e.id DESC
                LIMIT 200
                """, (rs, row) -> new Event(
                    rs.getLong("id"),
                    rs.getString("event_type"),
                    rs.getString("previous_state"),
                    rs.getString("new_state"),
                    instant(rs, "created_at")),
                attemptId);

        return response(rows);
    }

    private static Instant instant(
            java.sql.ResultSet rs,
            String column)
            throws java.sql.SQLException {

        var value = rs.getTimestamp(column);

        return value == null
                ? null : value.toInstant();
    }

    private static <T> ResponseEntity<T> response(T body) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(body);
    }

    public record Overview(
            long waiting,
            long reserved,
            long creating,
            long pending,
            long paid,
            long confirmed,
            long cancelled,
            long expired,
            long review,
            long reconciliation,
            @JsonFormat(shape = JsonFormat.Shape.STRING)
            BigDecimal confirmedAmount,
            String currency) {}

    public record Attempt(
            UUID attemptId,
            UUID orderId,
            String orderNumber,
            @JsonFormat(shape = JsonFormat.Shape.STRING)
            BigDecimal amount,
            String currency,
            String state,
            String providerStatus,
            String providerPaymentId,
            long queueSequence,
            boolean reconciliationRequired,
            String failureCode,
            String bankName,
            String cardLast4,
            Instant createdAt,
            Instant updatedAt,
            Instant expiresAt,
            Instant providerPaidAt,
            Instant confirmedAt,
            Instant prepareReceivedAt,
            Instant completeReceivedAt) {}

    public record AttemptPage(
            List<Attempt> rows,
            int page,
            int size,
            long total) {}

    public record Event(
            long id,
            String eventType,
            String previousState,
            String newState,
            Instant createdAt) {}
}
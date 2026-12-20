package uz.osonmarket.analytics.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsAdvertisementFinancialRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdvertisementFinancialRepository(
            JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record FinancialSnapshot(
        UUID orderId,
        String currency,
        String orderStatus,
        BigDecimal orderTotal,
        BigDecimal capturedAmount,
        BigDecimal refundedAmount,
        BigDecimal netReceivedAmount,
        long ledgerEntries,
        boolean fullyPaid,
        boolean partiallyPaid,
        boolean cancelled
    ) {}

    public boolean schemaAvailable() {

        return Boolean.TRUE.equals(
            jdbc.queryForObject("""
                SELECT
                    to_regclass(
                        'public.payment_ledger_entries'
                    ) IS NOT NULL
                    AND to_regclass(
                        'public.payment_transactions'
                    ) IS NOT NULL
                    AND to_regclass(
                        'public.payments'
                    ) IS NOT NULL
                    AND to_regclass(
                        'public.orders'
                    ) IS NOT NULL
                """, Boolean.class)
        );
    }

    public List<FinancialSnapshot> findOrderFinancials(
            UUID orderId,
            UUID userId,
            Instant asOf) {

        if (orderId == null
                || userId == null
                || asOf == null
                || asOf.isAfter(Instant.now())) {
            return List.of();
        }

        if (!schemaAvailable()) {
            return List.of();
        }

        return jdbc.query("""
            WITH selected_order AS (
                SELECT
                    o.id,
                    o.currency_code,
                    o.status,
                    o.grand_total

                FROM public.orders o

                WHERE o.id = ?
                  AND o.user_id = ?
                  AND o.reviewer_test_order IS FALSE
                  AND o.placed_at <= ?
                  AND o.grand_total IS NOT NULL
                  AND o.currency_code IS NOT NULL
            ),

            financial AS (
                SELECT
                    l.order_id,
                    t.currency,

                    SUM(l.gross) AS captured,
                    SUM(l.refunded) AS refunded,

                    COUNT(*) AS ledger_entries

                FROM public.payment_ledger_entries l

                JOIN selected_order o
                    ON o.id = l.order_id

                JOIN public.payment_transactions t
                    ON t.id = l.id

                JOIN public.payments p
                    ON p.id = t.payment_id
                    AND p.order_id = o.id

                WHERE l.recorded_at <= ?
                  AND t.currency = o.currency_code
                  AND p.currency = o.currency_code

                GROUP BY
                    l.order_id,
                    t.currency
            ),

            totals AS (
                SELECT
                    o.id AS order_id,
                    o.currency_code AS currency,
                    o.status AS order_status,
                    o.grand_total AS order_total,

                    COALESCE(
                        f.captured, 0
                    ) AS captured_amount,

                    COALESCE(
                        f.refunded, 0
                    ) AS refunded_amount,

                    COALESCE(f.captured, 0)
                        - COALESCE(f.refunded, 0)
                        AS net_received,

                    COALESCE(
                        f.ledger_entries, 0
                    ) AS ledger_entries

                FROM selected_order o

                LEFT JOIN financial f
                    ON f.order_id = o.id
                    AND f.currency = o.currency_code
            )

            SELECT
                order_id,
                currency,
                order_status,
                order_total,
                captured_amount,
                refunded_amount,
                net_received,
                ledger_entries,

                (
                    order_total > 0
                    AND net_received >= order_total
                ) AS fully_paid,

                (
                    net_received > 0
                    AND net_received < order_total
                ) AS partially_paid,

                (
                    order_status = 'CANCELLED'
                ) AS cancelled

            FROM totals
            """,
            (rs, row) -> new FinancialSnapshot(
                rs.getObject(
                    "order_id", UUID.class),

                rs.getString("currency"),

                rs.getString("order_status"),

                rs.getBigDecimal("order_total"),

                rs.getBigDecimal("captured_amount"),

                rs.getBigDecimal("refunded_amount"),

                rs.getBigDecimal("net_received"),

                rs.getLong("ledger_entries"),

                rs.getBoolean("fully_paid"),

                rs.getBoolean("partially_paid"),

                rs.getBoolean("cancelled")
            ),

            orderId,
            userId,

            OffsetDateTime.ofInstant(
                asOf, ZoneOffset.UTC),

            OffsetDateTime.ofInstant(
                asOf, ZoneOffset.UTC)
        );
    }
}
package uz.osonmarket.order;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class OrderPaymentSummaries {
    private final NamedParameterJdbcTemplate db;

    OrderPaymentSummaries(NamedParameterJdbcTemplate db) {
        this.db = db;
    }

    Map<UUID, Totals> load(Collection<UUID> ids) {
        if (ids.isEmpty() || !Boolean.TRUE.equals(db.queryForObject(
                "SELECT to_regclass('order_ledger_totals') IS NOT NULL",
                Map.of(), Boolean.class))) return Map.of();

        return db.query("""
                WITH pending AS (
                    SELECT order_id, SUM(requested_amount) AS amount FROM payments
                    WHERE order_id IN (:ids) AND status IN ('SUBMITTED', 'UNDER_REVIEW') GROUP BY order_id
                ), reviewer_totals AS (
                    SELECT order_id,
                        COALESCE(SUM(amount) FILTER (
                            WHERE event_type = 'PAYMENT_APPROVED'
                        ), 0) AS captured,
                        COALESCE(SUM(amount) FILTER (
                            WHERE event_type = 'REFUND_CONFIRMED'
                        ), 0) AS refunded
                    FROM reviewer_test_events
                    WHERE order_id IN (:ids)
                    GROUP BY order_id
                )
                SELECT a.id AS order_id,
                       CASE WHEN a.reviewer_test_order
                            THEN COALESCE(r.captured, 0)
                            ELSE l.captured END AS confirmed,
                       CASE WHEN a.reviewer_test_order
                            THEN COALESCE(r.refunded, 0)
                            ELSE l.refunded END AS refunded,
                       CASE WHEN a.reviewer_test_order
                            THEN 0 ELSE p.amount END AS pending,
                       NOT a.reviewer_test_order AND EXISTS (
                           SELECT 1 FROM payments c
                           WHERE c.order_id = a.id
                           AND c.payment_method_code = 'CASH'
                       ) AS cash
                FROM orders a
                LEFT JOIN order_ledger_totals l ON l.order_id = a.id
                LEFT JOIN reviewer_totals r ON r.order_id = a.id
                LEFT JOIN pending p ON p.order_id = a.id
                WHERE a.id IN (:ids)
                """, Map.of("ids", ids), rs -> {
            var result = new HashMap<UUID, Totals>();
            while (rs.next()) {
                result.put(rs.getObject("order_id", UUID.class),
                        new Totals(rs.getBigDecimal("confirmed"), rs.getBigDecimal("pending"), rs.getBigDecimal("refunded"), rs.getBoolean("cash")));
            }
            return result;
        });
    }

    record Totals(BigDecimal confirmed, BigDecimal pending, BigDecimal refunded, boolean cashFulfillment) {
        static final Totals NONE = new Totals(null, null, null, false);

        OrderView.PaymentSummary forOrder(CustomerOrder order) {
            boolean paid = order.paidAt != null || "NEW_PAID".equals(order.status);
            BigDecimal pendingAmount = pending == null ? BigDecimal.ZERO : pending;
            BigDecimal confirmedAmount = confirmed == null && !paid ? BigDecimal.ZERO : confirmed;
            BigDecimal refunds = refunded == null ? BigDecimal.ZERO : refunded;
            BigDecimal net = confirmedAmount == null ? null : confirmedAmount.subtract(refunds).max(BigDecimal.ZERO);
            BigDecimal remaining = paid && net == null ? BigDecimal.ZERO : order.grandTotal == null ? null
                    : order.grandTotal.subtract(net).max(BigDecimal.ZERO);
            BigDecimal available = remaining == null ? null : remaining.subtract(pendingAmount).max(BigDecimal.ZERO);
            boolean payable = available != null && available.signum() > 0
                    && !paid && ("PENDING".equals(order.status) || "NEW_UNPAID".equals(order.status)
                    || (cashFulfillment && OrderStatus.awaitsPayment(order.status)));
            return new OrderView.PaymentSummary(text(confirmedAmount), text(remaining), text(pendingAmount), payable, text(refunds), text(net));
        }

        private static String text(BigDecimal value) {
            return value == null ? null : value.toPlainString();
        }
    }
}

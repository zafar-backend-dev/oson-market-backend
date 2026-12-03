package uz.osonmarket.order;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class ReviewerOrderWorker {

    private static final Logger log =
            LoggerFactory.getLogger(ReviewerOrderWorker.class);

    private final JdbcTemplate jdbc;
    private final OrderOperationsService operations;

    public ReviewerOrderWorker(JdbcTemplate jdbc,
                               OrderOperationsService operations) {
        this.jdbc = jdbc;
        this.operations = operations;
    }

    @Scheduled(fixedDelay = 2000, initialDelay = 5000)
    public void advance() {
        var ids = jdbc.query("""
            SELECT o.id
            FROM orders o
            JOIN users u ON u.id = o.user_id
            WHERE o.reviewer_test_order IS TRUE
              AND u.reviewer_test_account IS TRUE
              AND u.status = 'ACTIVE'
              AND o.status IN (
                'PENDING', 'NEW_UNPAID', 'NEW_PAID',
                'PROCESSING', 'READY_FOR_PICKUP',
                'READY_FOR_DELIVERY', 'OUT_FOR_DELIVERY'
              )
              AND EXISTS (
                SELECT 1 FROM reviewer_test_events e
                WHERE e.order_id = o.id
                  AND e.event_type = 'PAYMENT_APPROVED'
              )
            ORDER BY o.placed_at ASC
            LIMIT 100
            """, (rs, row) -> rs.getObject("id", UUID.class));

        for (UUID id : ids) {
            try {
                operations.advanceReviewerOrder(id);
            } catch (RuntimeException ex) {
                log.warn("Reviewer order progression failed: {}", id, ex);
            }
        }
    }
}

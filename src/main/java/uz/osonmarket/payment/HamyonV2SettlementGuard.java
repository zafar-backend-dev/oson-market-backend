package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HamyonV2SettlementGuard {

    private final JdbcTemplate jdbc;

    public HamyonV2SettlementGuard(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<VerifiedPayment> lockVerified(UUID attemptId) {

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        return jdbc.query("""
                SELECT h.id,
                       h.order_id,
                       h.user_id,
                       h.shop_id,
                       h.bank_card_id,
                       h.destination_account_id,
                       h.provider_payment_id,
                       h.amount,
                       h.currency,
                       h.provider_paid_at
                FROM hamyon_v2_payments h
                JOIN orders o ON o.id = h.order_id
                JOIN payment_bank_cards c
                  ON c.id = h.bank_card_id
                WHERE h.id = ?
                  AND h.state = 'PAID'
                  AND h.provider_status = 'paid'
                  AND h.provider_payment_id IS NOT NULL
                  AND h.provider_created_at IS NOT NULL
                  AND h.provider_paid_at IS NOT NULL
                  AND h.complete_received_at IS NOT NULL
                  AND h.provider_paid_at >= h.provider_created_at
                  AND h.provider_paid_at < h.expires_at
                  AND h.provider_paid_at <= clock_timestamp()
                  AND h.amount > 0
                  AND h.currency = 'UZS'
                  AND h.user_id = o.user_id
                  AND o.reviewer_test_order IS FALSE
                  AND o.paid_at IS NULL
                  AND c.destination_account_id =
                      h.destination_account_id
                  AND NOT EXISTS (
                      SELECT 1
                      FROM payment_transactions t
                      WHERE t.hamyon_attempt_id = h.id
                  )
                  AND NOT EXISTS (
                      SELECT 1
                      FROM hamyon_payment_attempts legacy
                      WHERE legacy.provider_payment_id =
      h.provider_payment_id
  AND (
      legacy.id = h.id
      AND legacy.order_id = h.order_id
      AND legacy.user_id = h.user_id
      AND legacy.idempotency_key = h.idempotency_key
      AND legacy.shop_id = h.shop_id
      AND legacy.bank_card_id = h.bank_card_id
      AND legacy.destination_account_id = h.destination_account_id
      AND legacy.amount = h.amount
      AND legacy.currency = h.currency
      AND legacy.state = 'REVIEW'
      AND legacy.provider_status = 'paid'
      AND legacy.provider_created_at = h.provider_created_at
      AND legacy.provider_paid_at = h.provider_paid_at
      AND legacy.complete_received_at IS NOT NULL
      AND legacy.complete_received_at = h.complete_received_at
      AND legacy.expires_at = h.expires_at
      AND EXISTS (
          SELECT 1
          FROM hamyon_v2_events e
          WHERE e.payment_id = h.id
            AND e.event_type = 'LEGACY_IMPORT_PENDING'
      )
  ) IS NOT TRUE
)
                FOR UPDATE OF h, o
                """, this::map, attemptId)
                .stream().findFirst();
    }

    private VerifiedPayment map(
            ResultSet rs, int row) throws SQLException {

        return new VerifiedPayment(
                rs.getObject("id", UUID.class),
                rs.getObject("order_id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getString("shop_id"),
                rs.getObject("bank_card_id", UUID.class),
                rs.getObject("destination_account_id", UUID.class),
                rs.getString("provider_payment_id"),
                rs.getBigDecimal("amount"),
                rs.getString("currency"),
                rs.getTimestamp("provider_paid_at").toInstant());
    }

    public record VerifiedPayment(
            UUID attemptId,
            UUID orderId,
            UUID userId,
            String shopId,
            UUID cardId,
            UUID destinationAccountId,
            String providerPaymentId,
            BigDecimal amount,
            String currency,
            Instant paidAt) {
    }
}
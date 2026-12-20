package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;

import uz.osonmarket.auth.api.AuthException;

@Service
public class HamyonV2WebhookService {

    private final JdbcTemplate jdbc;
    private final ElectronicPaymentSettingsRepository settings;
    private final HamyonShopKeyCrypto crypto;

    public HamyonV2WebhookService(
            JdbcTemplate jdbc,
            ElectronicPaymentSettingsRepository settings,
            HamyonShopKeyCrypto crypto) {

        this.jdbc = jdbc;
        this.settings = settings;
        this.crypto = crypto;
    }

    @Transactional
    public UUID accept(
            MultiValueMap<String, String> form,
            boolean complete) {

        if (form.values().stream()
                .anyMatch(values -> values.size() != 1)) {
            throw invalid();
        }

        String shopId = field(form, "shop_id", 100);
        String paymentId = field(form, "payment_id", 128);
        String rawAmount = field(form, "amount", 24);
        String signature = field(form, "sign", 32);
        String orderId = field(form, "order_id", 36);

        String status = form.getFirst("status");

        if (!rawAmount.matches("[0-9]{1,17}(\\.[0-9]{1,2})?")
                || !paymentId.matches("[a-zA-Z0-9_-]{1,128}")) {
            throw invalid();
        }

        if (complete) {
            if (!"paid".equals(status)
                    && !"cancel".equals(status)) {
                throw invalid();
            }
        } else if (status != null
                && !"prepare".equals(status)
                && !"pending".equals(status)) {
            throw invalid();
        }

        UUID attemptId;

        try {
            attemptId = UUID.fromString(orderId);

            if (!attemptId.toString().equals(orderId)) {
                throw invalid();
            }
        } catch (IllegalArgumentException failure) {
            throw invalid();
        }

        BigDecimal amount = new BigDecimal(rawAmount);

        if (amount.signum() <= 0) {
            throw invalid();
        }

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        var config = settings.lockById(
                ElectronicPaymentSettings.SINGLETON_ID)
                .orElseThrow(
                        HamyonV2WebhookService::unauthorized);

        if (!shopId.equals(config.hamyonShopId)
                || config.hamyonShopKeyEncrypted == null) {
            throw unauthorized();
        }

        byte[] key = crypto.decrypt(
                shopId, config.hamyonShopKeyEncrypted);

        try {
            if (!HamyonWebhookService.validSignature(
                    shopId, paymentId,
                    rawAmount, key, signature)) {
                throw unauthorized();
            }
        } finally {
            Arrays.fill(key, (byte) 0);
        }

        var target = jdbc.query("""
                SELECT p.id, p.shop_id, p.amount,
                       p.state, p.provider_payment_id
                FROM hamyon_v2_payments p
                JOIN orders o ON o.id = p.order_id
                WHERE p.id = ?
                  AND NOT o.reviewer_test_order
                FOR UPDATE OF p
                """,
                (rs, row) -> new Target(
                        rs.getObject("id", UUID.class),
                        rs.getString("shop_id"),
                        rs.getBigDecimal("amount"),
                        rs.getString("state"),
                        rs.getString("provider_payment_id")),
                attemptId)
                .stream()
                .findFirst()
                .orElseThrow(
                        HamyonV2WebhookService::mismatch);

        if (!shopId.equals(target.shopId())
                || amount.compareTo(target.amount()) != 0
                || (target.paymentId() != null
                    && !paymentId.equals(target.paymentId()))) {
            throw mismatch();
        }

        if (!List.of(
                "CREATING", "UNKNOWN", "PENDING",
                "EXPIRED", "PAID", "REVIEW",
                "CONFIRMED", "CANCELLED"
        ).contains(target.state())) {
            throw mismatch();
        }

        if (target.paymentId() == null) {

            if (complete) {
                throw new AuthException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "payment.hamyon.webhook.bindingPending");
            }

            // Prepare can arrive before the create response.
            // Do not bind an unsigned order ID prematurely.
            int changed = jdbc.update("""
                    UPDATE hamyon_v2_payments
                    SET prepare_received_at = clock_timestamp(),
                        updated_at = clock_timestamp()
                    WHERE id = ?
                      AND prepare_received_at IS NULL
                    """, attemptId);

            if (changed == 1) {
                event(attemptId, "PREPARE_RECEIVED",
                        target.state());
            }

            return attemptId;
        }

        // A signed late paid signal belongs to the original UUID. Recheck status;
        // never attribute it to the retry or settle from this signal alone.
        if (complete && "paid".equals(status) && "CANCELLED".equals(target.state())) {
            int late = jdbc.update("""
                    UPDATE hamyon_v2_payments
                    SET state = 'REVIEW', reconciliation_required = TRUE,
                        failure_code = 'LATE_PAYMENT_SIGNAL',
                        updated_at = clock_timestamp()
                    WHERE id = ? AND state = 'CANCELLED'
                    """, attemptId);
            if (late == 1) {
                jdbc.update("""
                        INSERT INTO hamyon_v2_events
                            (payment_id, event_type, previous_state, new_state)
                        VALUES (?, 'LATE_PAYMENT_SIGNAL', 'CANCELLED', 'REVIEW')
                        """, attemptId);
            }
        }

        String sql = complete ? """
                UPDATE hamyon_v2_payments
                SET complete_received_at = clock_timestamp(),
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND complete_received_at IS NULL
                """ : """
                UPDATE hamyon_v2_payments
                SET prepare_received_at = clock_timestamp(),
                    updated_at = clock_timestamp()
                WHERE id = ?
                  AND prepare_received_at IS NULL
                """;

        int changed = jdbc.update(sql, attemptId);

        if (changed == 1) {
            event(
                    attemptId,
                    complete
                            ? "COMPLETE_RECEIVED"
                            : "PREPARE_RECEIVED",
                    target.state());
        }

        return attemptId;
    }

    private void event(
            UUID id, String type, String state) {

        jdbc.update("""
                INSERT INTO hamyon_v2_events (
                    payment_id, event_type,
                    previous_state, new_state
                )
                VALUES (?, ?, ?, ?)
                """, id, type, state, state);
    }

    private static String field(
            MultiValueMap<String, String> form,
            String name,
            int limit) {

        String value = form.getFirst(name);

        if (value == null
                || value.isBlank()
                || value.length() > limit
                || !value.equals(value.strip())
                || value.chars()
                        .anyMatch(Character::isISOControl)) {
            throw invalid();
        }

        return value;
    }

    private static AuthException invalid() {
        return new AuthException(
                HttpStatus.BAD_REQUEST,
                "payment.hamyon.webhook.invalid");
    }

    private static AuthException unauthorized() {
        return new AuthException(
                HttpStatus.UNAUTHORIZED,
                "payment.hamyon.webhook.signature");
    }

    private static AuthException mismatch() {
        return new AuthException(
                HttpStatus.CONFLICT,
                "payment.hamyon.webhook.mismatch");
    }

    private record Target(
            UUID id,
            String shopId,
            BigDecimal amount,
            String state,
            String paymentId) {}
}

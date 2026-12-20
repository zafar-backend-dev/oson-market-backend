package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MultiValueMap;
import uz.osonmarket.auth.api.AuthException;

@Service
class HamyonWebhookService {
    private final ElectronicPaymentSettingsRepository settings;
    private final HamyonShopKeyCrypto crypto;
    private final JdbcTemplate jdbc;

    HamyonWebhookService(ElectronicPaymentSettingsRepository settings, HamyonShopKeyCrypto crypto, JdbcTemplate jdbc) {
        this.settings = settings;
        this.crypto = crypto;
        this.jdbc = jdbc;
    }

    @Transactional
    public UUID accept(MultiValueMap<String, String> form, boolean complete) {
        if (form.values().stream().anyMatch(values -> values.size() != 1)) throw invalid();
        String shopId = field(form, "shop_id", 100, true);
        String paymentId = field(form, "payment_id", 128, true);
        String orderId = field(form, "order_id", 36, true);
        String rawAmount = field(form, "amount", 24, true);
        String sign = field(form, "sign", 32, true);
        String status = field(form, "status", 12, complete);
        field(form, "paid_at", 64, false);
        field(form, "reason", 160, false);
        if (!rawAmount.matches("[0-9]{1,17}(\\.[0-9]{1,2})?")
                || (complete && !"paid".equals(status) && !"cancel".equals(status))
                || (!complete && status != null && !"prepare".equals(status) && !"pending".equals(status))) {
            throw invalid();
        }
        UUID providerOrder;
        try {
            providerOrder = UUID.fromString(orderId);
            if (!providerOrder.toString().equals(orderId)) throw invalid();
        } catch (IllegalArgumentException ignored) {
            throw invalid();
        }

        var configured = settings.lockById(ElectronicPaymentSettings.SINGLETON_ID)
                .orElseThrow(HamyonWebhookService::unauthorized);
        if (!shopId.equals(configured.hamyonShopId) || configured.hamyonShopKeyEncrypted == null) throw unauthorized();
        byte[] key = crypto.decrypt(shopId, configured.hamyonShopKeyEncrypted);
        try {
            if (!validSignature(shopId, paymentId, rawAmount, key, sign)) throw unauthorized();
        } finally {
            Arrays.fill(key, (byte) 0);
        }

        Receipt target = jdbc.query("""
                SELECT a.id, a.shop_id, a.amount, a.state, a.provider_payment_id, a.prepare_payment_id
                FROM hamyon_payment_attempts a JOIN orders o ON o.id = a.order_id
                WHERE a.id = ? AND a.provider_order_id = ? AND NOT o.reviewer_test_order
                FOR UPDATE OF a
                """, (rs, row) -> new Receipt(rs.getObject("id", UUID.class), rs.getString("shop_id"),
                        rs.getBigDecimal("amount"), rs.getString("state"), rs.getString("provider_payment_id"),
                        rs.getString("prepare_payment_id")), providerOrder, providerOrder).stream().findFirst()
                .orElseThrow(HamyonWebhookService::mismatch);
        if (!shopId.equals(target.shopId()) || target.amount().compareTo(new BigDecimal(rawAmount)) != 0
                || target.paymentId() != null && !paymentId.equals(target.paymentId())
                || target.preparedId() != null && !paymentId.equals(target.preparedId())) {
            throw mismatch();
        }

        if (complete) {
            if (target.paymentId() == null && List.of("CREATING", "UNKNOWN", "REVIEW").contains(target.state())) {
                throw new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "payment.hamyon.webhook.bindingPending");
            }
            if (target.paymentId() == null || !List.of("OPEN", "REVIEW", "CONFIRMED", "RELEASED").contains(target.state())) {
                throw mismatch();
            }
            int received = jdbc.update("""
                    UPDATE hamyon_payment_attempts
                    SET complete_received_at = clock_timestamp(),
                        status_webhook_due = state IN ('OPEN','REVIEW') AND provider_status IS DISTINCT FROM 'paid',
                        status_poll_stopped = CASE WHEN state IN ('OPEN','REVIEW')
                            AND provider_status IS DISTINCT FROM 'paid' THEN false ELSE status_poll_stopped END,
                        next_status_poll_at = CASE WHEN status_failures = 0 AND state IN ('OPEN','REVIEW')
                            AND provider_status IS DISTINCT FROM 'paid' THEN clock_timestamp() ELSE next_status_poll_at END
                    WHERE id = ? AND complete_received_at IS NULL
                    """, target.id());
            return received == 1 ? target.id() : null;
        }

        if (!List.of("CREATING", "OPEN", "REVIEW", "CONFIRMED", "RELEASED").contains(target.state())
                || target.paymentId() == null && !"CREATING".equals(target.state())) {
            throw mismatch();
        }
        if (target.preparedId() == null) {
            // Prepare may precede the create reply. Keep the signed ID provisional until create validates it.
            int received = jdbc.update("""
                    UPDATE hamyon_payment_attempts a SET prepare_payment_id = ?, prepare_received_at = clock_timestamp()
                    WHERE a.id = ? AND NOT EXISTS (SELECT 1 FROM hamyon_payment_attempts other
                        WHERE other.id <> a.id AND (other.provider_payment_id = ? OR other.prepare_payment_id = ?))
                    """, paymentId, target.id(), paymentId, paymentId);
            if (received == 0) throw mismatch();
        }
        return null;
    }

    static boolean validSignature(String shopId, String paymentId, String rawAmount, byte[] key, String signature) {
        if (!signature.matches("[0-9a-fA-F]{32}")) return false;
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            digest.update((shopId + paymentId + rawAmount).getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(digest.digest(key), HexFormat.of().parseHex(signature));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("Hamyon signature algorithm unavailable");
        }
    }

    private static String field(MultiValueMap<String, String> form, String name, int limit, boolean required) {
        String value = form.getFirst(name);
        if (value == null && !required) return null;
        if (value == null || value.isBlank() || value.length() > limit || !value.equals(value.strip())
                || value.chars().anyMatch(Character::isISOControl)) throw invalid();
        return value;
    }

    private static AuthException invalid() {
        return new AuthException(HttpStatus.BAD_REQUEST, "payment.hamyon.webhook.invalid");
    }

    private static AuthException unauthorized() {
        return new AuthException(HttpStatus.UNAUTHORIZED, "payment.hamyon.webhook.signature");
    }

    private static AuthException mismatch() {
        return new AuthException(HttpStatus.CONFLICT, "payment.hamyon.webhook.mismatch");
    }

    private record Receipt(UUID id, String shopId, BigDecimal amount, String state, String paymentId, String preparedId) {}
}

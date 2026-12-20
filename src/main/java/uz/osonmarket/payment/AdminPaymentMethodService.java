package uz.osonmarket.payment;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;

@Service
public class AdminPaymentMethodService {
    private final PaymentMethodRepository methods;
    private final JdbcTemplate jdbc;

    public AdminPaymentMethodService(PaymentMethodRepository methods, JdbcTemplate jdbc) {
        this.methods = methods;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<MethodView> list() {
        return jdbc.query("""
                SELECT m.code, m.name_uz, m.name_ru, m.is_enabled, COUNT(c.id) AS ready_cards
                FROM payment_methods m LEFT JOIN payment_bank_cards c ON c.payment_method_id = m.id
                    AND c.active AND c.retired_at IS NULL
                    AND c.holder_name IS NOT NULL AND c.card_currency IS NOT NULL AND c.card_country IS NOT NULL
                GROUP BY m.id ORDER BY CASE m.code
                    WHEN 'VISA' THEN 1 WHEN 'MASTERCARD' THEN 2 WHEN 'HUMO' THEN 3
                    WHEN 'UZCARD' THEN 4 ELSE 5 END, m.code
                """, (rs, row) -> {
            var code = PaymentMethodCode.valueOf(rs.getString("code"));
            return new MethodView(code, rs.getString("name_uz"), rs.getString("name_ru"),
                    rs.getBoolean("is_enabled"), code == PaymentMethodCode.CASH ? null : rs.getLong("ready_cards"));
        });
    }

    @Transactional
    public void setEnabled(PaymentMethodCode code, boolean enabled) {
        if (code == PaymentMethodCode.CASH && !enabled) {
            throw new AuthException(HttpStatus.CONFLICT, "payment.method.cashRequired");
        }
        PaymentMethod method = methods.lockByCode(code)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "payment.method.notFound"));
        if (enabled && code != PaymentMethodCode.CASH && !Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM payment_bank_cards WHERE payment_method_id = ?
                    AND active AND retired_at IS NULL
                    AND holder_name IS NOT NULL AND card_currency IS NOT NULL AND card_country IS NOT NULL)
                """, Boolean.class, method.id))) {
            throw new AuthException(HttpStatus.CONFLICT, "payment.method.noReadyCards");
        }
        if (method.enabled != enabled) {
            method.enabled = enabled;
            method.updatedAt = Instant.now();
        }
    }

    public record MethodView(PaymentMethodCode code, String nameUz, String nameRu, boolean enabled, Long readyCards) {}
}

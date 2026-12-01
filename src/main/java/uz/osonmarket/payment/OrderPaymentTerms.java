package uz.osonmarket.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "order_payment_terms")
public class OrderPaymentTerms {
    @Id
    @Column(name = "order_id", nullable = false)
    UUID orderId;

    @Column(name = "amount_due", nullable = false, precision = 19, scale = 2)
    BigDecimal amountDue;

    @Column(name = "currency", nullable = false, length = 8)
    String currency;

    @Column(name = "locked_at", nullable = false)
    Instant lockedAt;

    protected OrderPaymentTerms() {
    }
}

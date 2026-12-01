package uz.osonmarket.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refunds")
public class Refund {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "capture_transaction_id", nullable = false)
    PaymentTransaction captureTransaction;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(name = "capture_kind", nullable = false, length = 20, insertable = false, updatable = false)
    PaymentTransactionKind captureKind;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 8)
    String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    RefundStatus status;

    @Column(name = "reason_code", nullable = false, length = 64)
    String reasonCode;

    @Column(name = "requested_at", nullable = false)
    Instant requestedAt;

    @Column(name = "confirmed_at", nullable = true)
    Instant confirmedAt;

    @Column(name = "reviewed_by_user_id", nullable = true)
    UUID reviewedByUserId;

    @Column(name = "idempotency_key", nullable = false)
    UUID idempotencyKey;

    protected Refund() {
    }
}

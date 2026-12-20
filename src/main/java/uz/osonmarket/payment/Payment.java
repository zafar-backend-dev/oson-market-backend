package uz.osonmarket.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Embedded;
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
@Table(name = "payments")
public class Payment {

    @Column(name = "hamyon_attempt_id", unique = true, updatable = false)
    UUID hamyonAttemptId;

    @Enumerated(EnumType.STRING)
    @Column(name = "electronic_system", length = 20, updatable = false)
    ElectronicPaymentSystem electronicSystem;

    @Embedded
    BankCardDetails cardDetails;

    @Column(name = "card_bank_name", length = 150)
    String cardBankName;

    @Column(name = "card_label_snapshot", length = 100)
    String cardLabelSnapshot;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    OrderPaymentTerms orderTerms;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_method_id", nullable = false)
    PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method_code", nullable = false, length = 30)
    PaymentMethodCode paymentMethodCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "bank_card_id", nullable = true)
    PaymentBankCard bankCard;

    @Column(name = "destination_account_id", nullable = true)
    UUID destinationAccountId;

    @Column(name = "requested_amount", nullable = false, precision = 19, scale = 2)
    BigDecimal requestedAmount;

    @Column(name = "currency", nullable = false, length = 8)
    String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    PaymentStatus status;

    @Column(name = "idempotency_key", nullable = false)
    UUID idempotencyKey;

    @Column(name = "prepared_at")
    Instant preparedAt;

    @Column(name = "submitted_at")
    Instant submittedAt;

    @Column(name = "reviewed_at", nullable = true)
    Instant reviewedAt;

    @Column(name = "reviewed_by_user_id", nullable = true)
    UUID reviewedByUserId;

    @Column(name = "rejection_reason_code", nullable = true, length = 64)
    String rejectionReasonCode;

    @Column(name = "decision_note", length = 1000)
    String decisionNote;

    protected Payment() {
    }
}

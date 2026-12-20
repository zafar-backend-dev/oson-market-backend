package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonIgnore;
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
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "payment_transactions")
@Immutable
public class PaymentTransaction {

    @Enumerated(EnumType.STRING)
    @Column(name = "confirmation_source", nullable = false, length = 20, updatable = false)
    PaymentConfirmationSource confirmationSource = PaymentConfirmationSource.ADMIN;

    @Column(name = "hamyon_attempt_id", unique = true, updatable = false)
    UUID hamyonAttemptId;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false)
    Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 20)
    PaymentTransactionKind kind;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 8)
    String currency;

    @Column(name = "destination_account_id", nullable = true)
    UUID destinationAccountId;

    @JsonIgnore
    @Column(name = "bank_reference_hmac", nullable = true, columnDefinition = "bytea")
    byte[] bankReferenceHmac;

    @JsonIgnore
    @Column(name = "encrypted_bank_reference", columnDefinition = "bytea")
    byte[] encryptedBankReference;

    @Column(name = "verification_note", length = 1000)
    String verificationNote;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "related_transaction_id", nullable = true)
    PaymentTransaction relatedTransaction;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "refund_id", nullable = true)
    Refund refund;

    @Column(name = "confirmed_by_user_id", nullable = true)
    UUID confirmedByUserId;

    @Column(name = "bank_posted_at", nullable = true)
    Instant bankPostedAt;

    @Column(name = "recorded_at", nullable = false)
    Instant recordedAt;

    @Column(name = "idempotency_key", nullable = false)
    UUID idempotencyKey;

    protected PaymentTransaction() {
    }
}

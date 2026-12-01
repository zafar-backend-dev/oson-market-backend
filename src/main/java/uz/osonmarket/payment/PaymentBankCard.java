package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Embedded;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_bank_cards")
public class PaymentBankCard {
    @Embedded
    BankCardDetails details;
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_method_id", nullable = false)
    PaymentMethod paymentMethod;

    @Column(name = "bank_name", nullable = false, length = 150)
    String bankName;

    @Column(name = "card_label", nullable = false, length = 100)
    String cardLabel;

    @JsonIgnore
    @Column(name = "pan_ciphertext", nullable = false, columnDefinition = "bytea")
    byte[] panCiphertext;

    @JsonIgnore
    @Column(name = "pan_nonce", nullable = false, columnDefinition = "bytea")
    byte[] panNonce;

    @Column(name = "key_version", nullable = false)
    int keyVersion;

    @Column(name = "pan_last4", nullable = false, length = 4)
    String panLast4;

    @JsonIgnore
    @Column(name = "pan_hmac", nullable = false, columnDefinition = "bytea")
    byte[] panHmac;

    @Column(name = "destination_account_id", nullable = false)
    UUID destinationAccountId;

    @Column(name = "active", nullable = false)
    boolean active;

    @Column(name = "created_at", nullable = false)
    Instant createdAt;

    @Column(name = "retired_at", nullable = true)
    Instant retiredAt;

    protected PaymentBankCard() {
    }
}

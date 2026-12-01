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
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "payment_receipts")
@Immutable
public class PaymentReceipt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    PaymentTransaction transaction;

    @Column(name = "receipt_number", nullable = false, length = 80)
    String receiptNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 24)
    PaymentReceiptType documentType;

    @JsonIgnore
    @Column(name = "encrypted_pdf", nullable = false, columnDefinition = "bytea")
    byte[] encryptedPdf;

    @JsonIgnore
    @Column(name = "content_sha256", nullable = false, columnDefinition = "bytea")
    byte[] contentSha256;

    @Column(name = "issued_at", nullable = false)
    Instant issuedAt;

    protected PaymentReceipt() {
    }
}

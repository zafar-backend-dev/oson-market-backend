package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "payment_proofs")
public class PaymentProof {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_id", nullable = false, unique = true)
    Payment payment;

    @JsonIgnore
    @Column(name = "encrypted_content", nullable = true, columnDefinition = "bytea")
    byte[] encryptedContent;

    @JsonIgnore
    @Column(name = "content_sha256", nullable = false, columnDefinition = "bytea")
    byte[] contentSha256;

    @Column(name = "mime_type", nullable = false, length = 64)
    String mimeType;

    @Column(name = "size_bytes", nullable = false)
    int sizeBytes;

    @Column(name = "uploaded_at", nullable = false)
    Instant uploadedAt;

    @Column(name = "finalized_at")
    Instant finalizedAt;

    @Column(name = "purge_after", nullable = true)
    Instant purgeAfter;

    @Column(name = "purged_at", nullable = true)
    Instant purgedAt;

    protected PaymentProof() {
    }
}

package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class PaymentProofDto {
    private PaymentProofDto() {}

    public record Upload(UUID proofId, PaymentStatus status) {}

    public record Submit(@NotNull UUID proofId) {}

    public record Submission(UUID paymentId, UUID proofId, PaymentStatus status, Instant submittedAt) {}

    public record Metadata(UUID proofId, String mimeType, int sizeBytes, Instant uploadedAt, Instant finalizedAt,
                           @JsonInclude(JsonInclude.Include.NON_NULL) Boolean duplicateScreenshot) {}
}

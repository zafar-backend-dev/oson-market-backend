package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AdminPaymentReviewDto {
    private AdminPaymentReviewDto() {}

    public record Approve(@NotNull BigDecimal amount, Instant bankPostedAt,
                          @Size(max = 160) String bankReference, boolean manualVerified,
                          @Size(max = 1000) String verificationNote, Instant cashReceivedAt) {
        @Override public String toString() { return "ApprovePayment"; }
    }

    public record Reject(@NotBlank @Size(max = 1000) String reason) {
        @Override public String toString() { return "RejectPayment"; }
    }

    public record Summary(UUID id, UUID orderId, PaymentStatus status, PaymentMethodCode method, String currency,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal requestedAmount, Instant submittedAt) {}

    public record Capture(UUID id, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
                          Instant bankPostedAt, UUID confirmedBy, boolean hasBankReference, String verificationNote) {}

    public record History(PaymentStatus from, PaymentStatus to, UUID actorId, Instant at) {}

    public record Detail(Summary payment, UUID reviewedBy, String reviewedByName, Instant reviewedAt, String decisionNote,
                         PaymentPreparationDto.Balance balance, PaymentProofDto.Metadata proof,
                         Capture capture, List<History> history) {}
}

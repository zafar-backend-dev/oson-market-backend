package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.time.Instant;
import java.util.UUID;

public final class PaymentPreparationDto {
    private PaymentPreparationDto() {}

    public record Cash(BigDecimal amount) {}

    public record Prepare(UUID cardId, BigDecimal amount) {}

    public record Balance(String currency,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal total,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal confirmed,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal remaining,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal refunded,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal netPaid) {}

    public record Option(UUID cardId, PaymentMethodCode method, String methodName,
                         String bankName, String cardLabel, String maskedCardNumber, String currency, String country,
                         @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal minimumAmount,
                         @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal maximumAmount) {}

    public record Draft(UUID paymentId, UUID idempotencyKey, UUID cardId, PaymentMethodCode method,
                        String bankName, String maskedCardNumber,
                        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount) {}

    public record StatusChange(PaymentStatus status, Instant at) {}

    public record Application(UUID id, PaymentMethodCode method, String currency, PaymentStatus status,
                              @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
                              Instant createdAt, String rejectionReason, List<StatusChange> history) {}

    public record Options(Balance balance, List<Option> cards, List<Draft> drafts,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal pending,
                          List<Application> applications,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal availableAmount,
                          boolean cashAvailable, ElectronicPaymentSystem activeElectronicSystem, boolean hamyonAvailable) {}

    public record Instructions(UUID paymentId, PaymentStatus status, Balance balance,
                               @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
                               Option card, String cardNumber, String holderName, String instruction) {
        @Override public String toString() { return "PaymentInstructions"; }
    }
}

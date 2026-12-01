package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class AdminBankCardDto {
    private AdminBankCardDto() {}

    public record Create(
            @NotNull PaymentMethodCode method,
            @NotBlank @Size(max = 150) String bankName,
            @NotBlank @Size(max = 100) String cardLabel,
            @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @NotBlank @Size(max = 32) String cardNumber,
            @NotNull @Valid Details details) {
        @Override public String toString() { return "CreateBankCard"; }
    }

    public record Edit(
            @NotBlank @Size(max = 150) String bankName,
            @NotBlank @Size(max = 100) String cardLabel,
            @NotNull @Valid Details details) {}

    public record Details(@NotBlank @Size(max = 150) String holderName,
                          @NotBlank @Size(max = 8) String currency,
                          @NotBlank @Size(max = 2) String country,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal minimumAmount,
                          @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal maximumAmount,
                          @Size(max = 1000) String instructionUz, @Size(max = 1000) String instructionRu) {
        static Details of(BankCardDetails value) {
            return value == null ? null : new Details(value.holderName, value.currency, value.country,
                    value.minimumAmount, value.maximumAmount, value.instructionUz, value.instructionRu);
        }
    }

    public record Activation(@NotNull Boolean active) {}

    public record Replace(
            @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @NotBlank @Size(max = 32) String cardNumber) {
        @Override public String toString() { return "ReplaceBankCard"; }
    }

    public record Card(UUID id, PaymentMethodCode method, String bankName, String cardLabel,
                       String maskedCardNumber, boolean active, Instant createdAt, Instant retiredAt, Details details) {}
}

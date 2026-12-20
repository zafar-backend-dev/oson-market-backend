package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class AdminElectronicPaymentDto {
    private AdminElectronicPaymentDto() {}

    public record Activation(@NotNull ElectronicPaymentSystem system) {}

    public record SaveHamyon(
            @NotBlank @Size(max = 100) String shopId,
            @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @Size(max = 4096) String shopKey,
            @NotNull UUID bankCardId) {
        @Override
        public String toString() {
            return "SaveHamyon";
        }
    }

    public record Active(ElectronicPaymentSystem activeSystem, boolean cashActive) {}

    public record Catalog(ElectronicPaymentSystem activeSystem, boolean cashActive, List<SystemView> systems) {}

    public record SystemView(ElectronicPaymentSystem system, List<String> providers, boolean active,
                             boolean configured, boolean canActivate, String blockedReason) {}

    public record HamyonConfiguration(String shopId, Card bankCard, boolean shopKeyPresent) {}

    public record Readiness(boolean configured, boolean ready, boolean canActivate, String blockedReason) {}

    public record Card(UUID id, PaymentMethodCode type, String maskedCardNumber, String holderName, String bankName) {}
}

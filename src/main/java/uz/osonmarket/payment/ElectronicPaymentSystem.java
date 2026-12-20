package uz.osonmarket.payment;

import java.util.List;

enum ElectronicPaymentSystem {
    SCREENSHOT("VISA", "MASTERCARD", "UZCARD", "HUMO"),
    HAMYON_API("UZCARD", "HUMO"),
    MERCHANT("CLICK", "PAYME");

    private final List<String> providerCodes;

    ElectronicPaymentSystem(String... providerCodes) {
        this.providerCodes = List.of(providerCodes);
    }

    boolean supports(String providerCode) {
        return providerCodes.contains(providerCode);
    }

    List<String> providerCodes() {
        return providerCodes;
    }
}

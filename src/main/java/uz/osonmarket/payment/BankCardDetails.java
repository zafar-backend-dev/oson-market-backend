package uz.osonmarket.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;

@Embeddable
class BankCardDetails {
    @Column(name = "holder_name", length = 150)
    String holderName;

    @Column(name = "card_currency", length = 8)
    String currency;

    @Column(name = "card_country", length = 2)
    String country;

    @Column(name = "card_minimum_amount", precision = 19, scale = 2)
    BigDecimal minimumAmount;

    @Column(name = "card_maximum_amount", precision = 19, scale = 2)
    BigDecimal maximumAmount;

    @Column(name = "card_instruction_uz", length = 1000)
    String instructionUz;

    @Column(name = "card_instruction_ru", length = 1000)
    String instructionRu;

    protected BankCardDetails() {}

    BankCardDetails(String holderName, String currency, String country, BigDecimal minimumAmount, BigDecimal maximumAmount, String instructionUz, String instructionRu) {
        this.holderName = holderName;
        this.currency = currency;
        this.country = country;
        this.minimumAmount = minimumAmount;
        this.maximumAmount = maximumAmount;
        this.instructionUz = instructionUz;
        this.instructionRu = instructionRu;
    }

    BankCardDetails snapshot() {
        return new BankCardDetails(holderName, currency, country, minimumAmount, maximumAmount, instructionUz, instructionRu);
    }

    boolean complete() {
        return holderName != null && currency != null && country != null;
    }

    boolean allows(BigDecimal amount) {
        return (minimumAmount == null || amount.compareTo(minimumAmount) >= 0)
                && (maximumAmount == null || amount.compareTo(maximumAmount) <= 0);
    }
}

package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.UUID;

import org.hibernate.Hibernate;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import uz.osonmarket.auth.api.AuthException;

@Service
public class HamyonV2ConfigurationService {

    private final ElectronicPaymentSettingsRepository settings;
    private final PaymentBankCardRepository cards;
    private final HamyonShopKeyCrypto shopCrypto;
    private final BankCardCrypto cardCrypto;
    private final Environment environment;

    public HamyonV2ConfigurationService(
            ElectronicPaymentSettingsRepository settings,
            PaymentBankCardRepository cards,
            HamyonShopKeyCrypto shopCrypto,
            BankCardCrypto cardCrypto,
            Environment environment) {

        this.settings = settings;
        this.cards = cards;
        this.shopCrypto = shopCrypto;
        this.cardCrypto = cardCrypto;
        this.environment = environment;
    }

    public boolean enabled() {
        return environment.acceptsProfiles(
                Profiles.of("local-test"))
                && environment.getProperty(
                        "app.hamyon-v2-enabled",
                        Boolean.class, false)
                && environment.getProperty(
                        "app.hamyon-real-enabled",
                        Boolean.class, false);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Configuration load(BigDecimal amount) {

        if (!enabled()) {
            throw error("configurationMissing");
        }

        if (amount == null || amount.signum() <= 0) {
            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "payment.prepare.amount");
        }

        var current = settings.lockById(
                ElectronicPaymentSettings.SINGLETON_ID)
                .orElseThrow(() ->
                        error("configurationMissing"));

        if (current.activeSystem
                != ElectronicPaymentSystem.HAMYON_API
                || current.hamyonShopId == null
                || current.hamyonShopId.isBlank()
                || current.hamyonShopKeyEncrypted == null
                || current.hamyonCard == null) {

            throw error("configurationMissing");
        }

        UUID cardId = PaymentPreparationService.cardId(
                current.hamyonCard);

        var card = Hibernate.unproxy(
                cards.lockById(cardId)
                        .orElseThrow(() ->
                                error("cardUnavailable")),
                PaymentBankCard.class);

        var method = Hibernate.unproxy(
                card.paymentMethod,
                PaymentMethod.class);

        if (!card.active
                || card.retiredAt != null
                || card.destinationAccountId == null
                || card.details == null
                || !card.details.complete()
                || !"UZS".equals(card.details.currency)
                || !card.details.allows(amount)
                || !ElectronicPaymentSystem.HAMYON_API
                        .supports(method.code.name())) {

            throw error("cardUnavailable");
        }

        String number = cardCrypto.decrypt(card);

        byte[] key = shopCrypto.decrypt(
                current.hamyonShopId,
                current.hamyonShopKeyEncrypted);

        return new Configuration(
                current.hamyonShopId,
                key,
                card.id,
                card.destinationAccountId,
                method.code.name(),
                number,
                card.details.holderName,
                card.bankName);
    }

    private static AuthException error(String code) {
        return new AuthException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "payment.hamyon." + code);
    }

    public record Configuration(
            String shopId,
            byte[] shopKey,
            UUID cardId,
            UUID destinationAccountId,
            String provider,
            String cardNumber,
            String holderName,
            String bankName
    ) implements AutoCloseable {

        @Override
        public void close() {
            if (shopKey != null) {
                Arrays.fill(shopKey, (byte) 0);
            }
        }

        @Override
        public String toString() {
            return "HamyonV2Configuration";
        }
    }
}
package uz.osonmarket.payment;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;

import static uz.osonmarket.payment.AdminElectronicPaymentDto.*;
import static uz.osonmarket.payment.ElectronicPaymentSystem.*;

@Service
class ElectronicPaymentSettingsService {
    private static final String INTEGRATION_PENDING = "payment.system.integrationPending";
    private final ElectronicPaymentSettingsRepository settings;
    private final PaymentBankCardRepository cards;
    private final HamyonShopKeyCrypto crypto;

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.core.env.Environment environment;

    private boolean localHamyonEnabled() {
        return environment != null
                && environment.acceptsProfiles(org.springframework.core.env.Profiles.of("local-test"))
                && environment.getProperty("app.hamyon-real-enabled", Boolean.class, false)
                && !environment.getProperty("app.outbound-enabled", Boolean.class, true);
    }

    private boolean canActivateHamyon(ElectronicPaymentSettings current) {
        return localHamyonEnabled()
                && configured(current)
                && eligible(Hibernate.unproxy(current.hamyonCard, PaymentBankCard.class))
                && crypto.canRead(current.hamyonShopId, current.hamyonShopKeyEncrypted);
    }

    ElectronicPaymentSettingsService(ElectronicPaymentSettingsRepository settings,
                                     PaymentBankCardRepository cards, HamyonShopKeyCrypto crypto) {
        this.settings = settings;
        this.cards = cards;
        this.crypto = crypto;
    }

    @Transactional(readOnly = true)
    public Catalog list() {
        ElectronicPaymentSettings current = currentSettings();
        boolean screenshotConfigured = cards.findByActiveTrueAndRetiredAtIsNullOrderByCreatedAtDescIdDesc()
                .stream().anyMatch(card -> usable(card) && SCREENSHOT.supports(method(card).name()));
        List<SystemView> systems = Arrays.stream(ElectronicPaymentSystem.values()).map(system ->
                new SystemView(system, system.providerCodes(), current.activeSystem == system,
                        switch (system) {
                            case SCREENSHOT -> screenshotConfigured;
                            case HAMYON_API -> configured(current);
                            case MERCHANT -> false;
                        },
                        (system == SCREENSHOT || (system == HAMYON_API && canActivateHamyon(current))), (system == SCREENSHOT || (system == HAMYON_API && canActivateHamyon(current))) ? null : INTEGRATION_PENDING)).toList();
        return new Catalog(current.activeSystem, true, systems);
    }

    @Transactional(readOnly = true)
    public Active active() {
        return new Active(currentSettings().activeSystem, true);
    }

    @Transactional
    public Active activate(ElectronicPaymentSystem system) {
        if (system == null) throw new AuthException(HttpStatus.BAD_REQUEST, "request.invalid");
        ElectronicPaymentSettings current = lockedSettings();
        if (system != SCREENSHOT && !(system == HAMYON_API && canActivateHamyon(current))) {
            throw new AuthException(HttpStatus.CONFLICT, INTEGRATION_PENDING);
        }
        current.activeSystem = system;
        return new Active(system, true);
    }

    @Transactional(readOnly = true)
    public HamyonConfiguration configuration() {
        return configuration(currentSettings());
    }

    @Transactional(readOnly = true)
    public Readiness readiness() {
        ElectronicPaymentSettings current = currentSettings();
        if (!configured(current)) return new Readiness(false, false, false, "payment.hamyon.configurationMissing");
        if (!eligible(Hibernate.unproxy(current.hamyonCard, PaymentBankCard.class))) {
            return new Readiness(true, false, false, "payment.hamyon.cardUnavailable");
        }
        if (!crypto.canRead(current.hamyonShopId, current.hamyonShopKeyEncrypted)) {
            return new Readiness(true, false, false, "payment.hamyon.cryptoUnavailable");
        }
        return new Readiness(true, true, localHamyonEnabled(), localHamyonEnabled() ? null : INTEGRATION_PENDING);
    }

    @Transactional(readOnly = true)
    public List<Card> hamyonCards() {
        return cards.findByActiveTrueAndRetiredAtIsNullOrderByCreatedAtDescIdDesc()
                .stream().filter(ElectronicPaymentSettingsService::eligible)
                .map(ElectronicPaymentSettingsService::cardView).toList();
    }

    @Transactional
    public HamyonConfiguration saveHamyonConfiguration(String shopId, String shopKey, UUID cardId) {
        if (shopId == null || shopId.isBlank() || shopId.length() > 100 || cardId == null
                || (shopKey != null && shopKey.length() > 4096)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "request.invalid");
        }
        ElectronicPaymentSettings current = lockedSettings();
        PaymentBankCard card = cards.lockById(cardId)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "payment.card.notFound"));
        if (!HAMYON_API.supports(method(card).name())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.hamyon.cardType");
        }
        if (!usable(card)) throw new AuthException(HttpStatus.CONFLICT, "payment.hamyon.cardUnavailable");

        String normalizedShopId = shopId.strip();
        byte[] encrypted = current.hamyonShopKeyEncrypted;
        if (shopKey != null && !shopKey.isBlank()) {
            encrypted = crypto.encrypt(normalizedShopId, shopKey);
        } else if (encrypted == null) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.hamyon.shopKeyRequired");
        } else if (!normalizedShopId.equals(current.hamyonShopId)) {
            encrypted = crypto.rebind(current.hamyonShopId, normalizedShopId, encrypted);
        }

        current.hamyonShopId = normalizedShopId;
        current.hamyonShopKeyEncrypted = encrypted;
        current.hamyonCard = card;
        return configuration(current);
    }

    private ElectronicPaymentSettings currentSettings() {
        return settings.findById(ElectronicPaymentSettings.SINGLETON_ID)
                .orElseThrow(ElectronicPaymentSettingsService::missingSettings);
    }

    private ElectronicPaymentSettings lockedSettings() {
        return settings.lockById(ElectronicPaymentSettings.SINGLETON_ID)
                .orElseThrow(ElectronicPaymentSettingsService::missingSettings);
    }

    private static AuthException missingSettings() {
        return new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "payment.system.settingsUnavailable");
    }

    private static boolean configured(ElectronicPaymentSettings current) {
        return current.hamyonShopId != null && current.hamyonCard != null && current.hamyonShopKeyEncrypted != null;
    }

    private static HamyonConfiguration configuration(ElectronicPaymentSettings current) {
        Card card = current.hamyonCard == null ? null : cardView(Hibernate.unproxy(current.hamyonCard, PaymentBankCard.class));
        return new HamyonConfiguration(current.hamyonShopId, card, current.hamyonShopKeyEncrypted != null);
    }

    private static boolean eligible(PaymentBankCard card) {
        return usable(card) && HAMYON_API.supports(method(card).name());
    }

    private static boolean usable(PaymentBankCard card) {
        return card.active && card.retiredAt == null && card.details != null && card.details.complete()
                && !card.details.holderName.isBlank() && !card.bankName.isBlank();
    }

    private static PaymentMethodCode method(PaymentBankCard card) {
        return Hibernate.unproxy(card.paymentMethod, PaymentMethod.class).code;
    }

    private static Card cardView(PaymentBankCard card) {
        return new Card(card.id, method(card), "•••• " + card.panLast4,
                card.details == null ? null : card.details.holderName, card.bankName);
    }
}

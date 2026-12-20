package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import uz.osonmarket.auth.api.AuthException;

import static uz.osonmarket.payment.HamyonApiClient.error;

@Service
class HamyonPaymentCreationService {
    private final PaymentPreparationService preparation;
    private final OrderPaymentTermsRepository terms;
    private final ElectronicPaymentSettingsRepository settings;
    private final PaymentBankCardRepository cards;
    private final BankCardCrypto cardCrypto;
    private final HamyonShopKeyCrypto shopCrypto;
    private final HamyonApiClient client;
    private final HamyonPaymentQueue queue;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    HamyonPaymentCreationService(PaymentPreparationService preparation, OrderPaymentTermsRepository terms,
                                 ElectronicPaymentSettingsRepository settings, PaymentBankCardRepository cards,
                                 BankCardCrypto cardCrypto, HamyonShopKeyCrypto shopCrypto, HamyonApiClient client,
                                 JdbcTemplate jdbc, HamyonPaymentQueue queue, PlatformTransactionManager transactions) {
        this.preparation = preparation;
        this.terms = terms;
        this.settings = settings;
        this.cards = cards;
        this.cardCrypto = cardCrypto;
        this.shopCrypto = shopCrypto;
        this.client = client;
        this.jdbc = jdbc;
        this.queue = queue;
        this.transaction = new TransactionTemplate(transactions);
    }

    // Commit the attempt before dispatch. A crash after committing must never lead to a second POST.
    @Transactional(propagation = Propagation.NEVER)
    public Instructions create(UUID owner, UUID orderId, UUID attemptId) {
        Objects.requireNonNull(attemptId, "Attempt ID is required");
        Reservation reservation = Objects.requireNonNull(transaction.execute(
                status -> reserve(owner, orderId, attemptId)));
        HamyonPaymentQueue.Attempt attempt = reservation.attempt();
        if (attempt.expiresAt() != null) return instructions(reservation, attempt.expiresAt());

        try {
            byte[] shopKey = shopCrypto.decrypt(attempt.shopId(), reservation.encryptedKey());
            HamyonApiClient.Created created;
            try {
                created = client.create(attempt.shopId(), shopKey, attempt.amount(), attempt.providerOrderId(),
                        reservation.cardNumber(), attempt.provider());
            } finally {
                Arrays.fill(shopKey, (byte) 0);
            }
            String state = transaction.execute(tx -> {
                lockSettings();
                return jdbc.query("""
                    UPDATE hamyon_payment_attempts a
                    SET state = CASE WHEN state = 'CREATING' THEN 'OPEN' ELSE state END,
                        provider_payment_id = ?, expires_at = ?, provider_expires_at = ?, provider_expires_in = ?
                    WHERE a.id = ? AND state IN ('CREATING','REVIEW') AND provider_payment_id IS NULL
                        AND (prepare_payment_id IS NULL OR prepare_payment_id = ?)
                        AND NOT EXISTS (SELECT 1 FROM hamyon_payment_attempts other
                            WHERE other.id <> a.id AND other.prepare_payment_id = ?)
                    RETURNING state
                    """, (rs, row) -> rs.getString(1), created.paymentId(), Timestamp.from(created.expiresAt()),
                    Timestamp.from(created.providerExpiry()), created.expiresIn(), attempt.id(),
                    created.paymentId(), created.paymentId()).stream().findFirst().orElse(null);
            });
            if (!"OPEN".equals(state)) {
                throw error(HttpStatus.CONFLICT, "attemptPending");
            }
            return instructions(reservation, created.expiresAt());
        } catch (RuntimeException failure) {
            try {
                jdbc.update("""
                        UPDATE hamyon_payment_attempts SET state = 'UNKNOWN', review_reason = ?
                        WHERE id = ? AND state = 'CREATING'
                        """, failure instanceof AuthException safe && "payment.hamyon.create.timeout".equals(safe.code())
                        ? "TIMEOUT" : "UNKNOWN", attempt.id());
            } catch (DataAccessException ignored) {
                // CREATING also blocks any new POST when the database cannot record UNKNOWN.
            }
            if (failure instanceof AuthException safe) throw safe;
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "attemptPending");
        }
    }

    @Transactional
    public HamyonPaymentQueue.View request(UUID owner, UUID orderId, UUID idempotencyKey) {
        Objects.requireNonNull(idempotencyKey, "Idempotency key is required");
        var order = preparation.ownedOrder(owner, orderId, true);
        var configured = lockSettings();
        requireActive(configured);
        queue.advance();
        var attempt = queue.find(owner, orderId, idempotencyKey);
        if (attempt != null) return queue.view(attempt, true);
        if (queue.existing(owner, orderId) != null) throw error(HttpStatus.CONFLICT, "attemptPending");

        var currentTerms = terms.findById(orderId).orElse(null);
        BigDecimal amount = availableAmount(order, currentTerms);
        PaymentBankCard card = configuredCard(configured, amount);
        preparation.lockTerms(order, currentTerms);
        queue.insert(owner, orderId, idempotencyKey, configured.hamyonShopId, card, amount, provider(card));
        queue.advance();
        return queue.view(queue.find(owner, orderId, idempotencyKey), true);
    }

    @Transactional
    public HamyonPaymentQueue.View status(UUID owner, UUID orderId, UUID attemptId) {
        preparation.ownedOrder(owner, orderId, true);
        var configured = lockSettings();
        queue.findById(owner, orderId, attemptId);
        queue.advance();
        return queue.view(queue.findById(owner, orderId, attemptId), enabled(configured));
    }

    @Transactional
    public HamyonPaymentQueue.View leave(UUID owner, UUID orderId, UUID attemptId) {
        preparation.ownedOrder(owner, orderId, true);
        var configured = lockSettings();
        var attempt = queue.findById(owner, orderId, attemptId);
        if (!"WAITING".equals(attempt.state()) && !"RESERVED".equals(attempt.state()) && !"LEFT".equals(attempt.state())
                && !"INVALID".equals(attempt.state())) {
            throw error(HttpStatus.CONFLICT, "attemptPending");
        }
        queue.end(attemptId, false);
        queue.advance();
        return queue.view(queue.findById(owner, orderId, attemptId), enabled(configured));
    }

    private Reservation reserve(UUID owner, UUID orderId, UUID attemptId) {
        var order = preparation.ownedOrder(owner, orderId, true);
        var configured = lockSettings();
        requireActive(configured);
        queue.findById(owner, orderId, attemptId);
        queue.advance();
        var attempt = queue.findById(owner, orderId, attemptId);
        BigDecimal amount = availableAmount(order, terms.findById(orderId).orElse(null));
        if (amount.compareTo(attempt.amount()) != 0) throw error(HttpStatus.CONFLICT, "orderUnavailable");

        if ("OPEN".equals(attempt.state()) && attempt.expiresAt().isAfter(Instant.now())) {
            PaymentBankCard card = card(attempt.cardId());
            if (provider(card) != attempt.provider()) throw error(HttpStatus.CONFLICT, "configurationMissing");
            return new Reservation(attempt, null, cardCrypto.decrypt(card), card.details.holderName, card.bankName);
        }

        if (!"RESERVED".equals(attempt.state())) throw error(HttpStatus.CONFLICT, "attemptPending");
        PaymentBankCard card = configuredCard(configured, amount);
        if (!card.id.equals(attempt.cardId()) || !configured.hamyonShopId.equals(attempt.shopId())
                || provider(card) != attempt.provider()) {
            throw error(HttpStatus.CONFLICT, "configurationMissing");
        }
        String cardNumber = cardCrypto.decrypt(card);
        if (!queue.claim(attempt.id())) throw error(HttpStatus.CONFLICT, "attemptPending");
        return new Reservation(attempt, configured.hamyonShopKeyEncrypted, cardNumber, card.details.holderName, card.bankName);
    }

    private ElectronicPaymentSettings lockSettings() {
        return settings.lockById(ElectronicPaymentSettings.SINGLETON_ID)
                .orElseThrow(() -> error(HttpStatus.SERVICE_UNAVAILABLE, "configurationMissing"));
    }

    private static boolean enabled(ElectronicPaymentSettings configured) {
        return configured.activeSystem == ElectronicPaymentSystem.HAMYON_API;
    }

    private static void requireActive(ElectronicPaymentSettings configured) {
        if (!enabled(configured)) throw error(HttpStatus.CONFLICT, "inactive");
    }

    private BigDecimal availableAmount(PaymentPreparationService.Order order, OrderPaymentTerms currentTerms) {
        if (order.reviewerTestOrder() || !PaymentPreparationService.payable(order)) {
            throw error(HttpStatus.CONFLICT, "orderUnavailable");
        }
        var balance = preparation.balance(order, currentTerms);
        BigDecimal amount = balance.remaining().subtract(preparation.pendingAmount(order.id())).setScale(2);
        if (!"UZS".equals(balance.currency()) || amount.signum() <= 0) {
            throw error(HttpStatus.CONFLICT, "orderUnavailable");
        }
        return amount;
    }

    private PaymentBankCard configuredCard(ElectronicPaymentSettings configured, BigDecimal amount) {
        if (configured.hamyonShopId == null || configured.hamyonShopKeyEncrypted == null || configured.hamyonCard == null) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "configurationMissing");
        }
        PaymentBankCard card = card(PaymentPreparationService.cardId(configured.hamyonCard));

        if (!ElectronicPaymentSystem.HAMYON_API.supports(provider(card).name())
                || !"UZS".equals(card.details.currency) || !card.details.allows(amount)
                || !shopCrypto.canRead(configured.hamyonShopId, configured.hamyonShopKeyEncrypted)) {
            throw error(HttpStatus.CONFLICT, "configurationMissing");
        }
        return card;
    }

    private PaymentBankCard card(UUID id) {
        PaymentBankCard card = cards.lockById(id).map(value -> Hibernate.unproxy(value, PaymentBankCard.class))
                .orElseThrow(() -> error(HttpStatus.SERVICE_UNAVAILABLE, "configurationMissing"));
        if (!card.active || card.retiredAt != null || card.details == null || !card.details.complete()) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "configurationMissing");
        }
        return card;
    }

    private static PaymentMethodCode provider(PaymentBankCard card) {
        return Hibernate.unproxy(card.paymentMethod, PaymentMethod.class).code;
    }

    private static Instructions instructions(Reservation reservation, Instant expiry) {
        HamyonPaymentQueue.Attempt attempt = reservation.attempt();
        if (!expiry.isAfter(Instant.now())) throw error(HttpStatus.CONFLICT, "attemptPending");
        return new Instructions(attempt.id(), attempt.amount(), attempt.provider(), reservation.cardNumber(),
                reservation.holderName(), reservation.bankName(), expiry);
    }

    private record Reservation(HamyonPaymentQueue.Attempt attempt, byte[] encryptedKey, String cardNumber, String holderName,
                               String bankName) {
        @Override public String toString() { return "Hamyon reservation"; }
    }

    record Instructions(UUID attemptId, BigDecimal amount, PaymentMethodCode provider, String cardNumber,
                        String holderName, String bankName, Instant expiresAt) {
        @Override public String toString() { return "Hamyon payment instructions"; }
    }
}

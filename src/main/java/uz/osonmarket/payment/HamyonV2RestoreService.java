package uz.osonmarket.payment;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.Hibernate;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.api.AuthException;

@Service
public class HamyonV2RestoreService {

    private final JdbcTemplate jdbc;
    private final PaymentBankCardRepository cards;
    private final BankCardCrypto crypto;
    private final HamyonV2OrderGuard orderGuard;
    private final HamyonV2ConfigurationService configuration;

    public HamyonV2RestoreService(
            JdbcTemplate jdbc,
            PaymentBankCardRepository cards,
            BankCardCrypto crypto,
            HamyonV2OrderGuard orderGuard,
            HamyonV2ConfigurationService configuration) {

        this.jdbc = jdbc;
        this.cards = cards;
        this.crypto = crypto;
        this.orderGuard = orderGuard;
        this.configuration = configuration;
    }

    @Transactional
    public HamyonV2CreationService.Instructions restore(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        if (!configuration.enabled()) {
            throw unavailable();
        }

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        var target = jdbc.query("""
                SELECT bank_card_id,
                       destination_account_id,
                       amount,
                       expires_at
                FROM hamyon_v2_payments
                WHERE id = ?
                  AND order_id = ?
                  AND user_id = ?
                  AND state = 'PENDING'
                  AND provider_payment_id IS NOT NULL
                  AND provider_status IS DISTINCT FROM 'paid'
                  AND complete_received_at IS NULL
                  AND expires_at > clock_timestamp()
                FOR UPDATE
                """,
                (rs, row) -> new Target(
                        rs.getObject("bank_card_id", UUID.class),
                        rs.getObject("destination_account_id", UUID.class),
                        rs.getBigDecimal("amount"),
                        rs.getTimestamp("expires_at").toInstant()),
                attemptId, orderId, owner)
                .stream()
                .findFirst()
                .orElseThrow(HamyonV2RestoreService::unavailable);

        orderGuard.validate(owner, orderId, target.amount());

        var card = Hibernate.unproxy(
                cards.lockById(target.cardId())
                        .orElseThrow(HamyonV2RestoreService::unavailable),
                PaymentBankCard.class);

        if (!card.active
                || card.retiredAt != null
                || card.details == null
                || !card.details.complete()
                || !"UZS".equals(card.details.currency)
                || !target.destination().equals(
                        card.destinationAccountId)) {

            throw unavailable();
        }

        var method = Hibernate.unproxy(
                card.paymentMethod, PaymentMethod.class);

        if (!ElectronicPaymentSystem.HAMYON_API
                .supports(method.code.name())) {

            throw unavailable();
        }

        String number = crypto.decrypt(card);

        Instant now = Instant.now();

        if (!target.expiresAt().isAfter(now)) {
            throw unavailable();
        }

        return new HamyonV2CreationService.Instructions(
                attemptId,
                target.amount(),
                "UZS",
                method.code.name(),
                number,
                card.details.holderName,
                card.bankName,
                target.expiresAt(),
                now);
    }

    private static AuthException unavailable() {

        return new AuthException(
                HttpStatus.CONFLICT,
                "payment.hamyon.create.attemptPending");
    }

    private record Target(
            UUID cardId,
            UUID destination,
            java.math.BigDecimal amount,
            Instant expiresAt) {}
}
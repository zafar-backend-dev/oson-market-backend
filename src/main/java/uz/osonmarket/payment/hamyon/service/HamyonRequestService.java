package uz.osonmarket.payment.hamyon.service;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.payment.HamyonV2OrderGuard;
import uz.osonmarket.payment.HamyonRetryPolicy;
import uz.osonmarket.payment.HamyonV2ConfigurationService;
import uz.osonmarket.payment.hamyon.model.HamyonPayment;
import uz.osonmarket.payment.hamyon.repository.HamyonPaymentRepository;

@Service
public class HamyonRequestService {

    private final JdbcTemplate jdbc;
    private final HamyonPaymentRepository repository;
    private final HamyonV2OrderGuard orderGuard;
    private final HamyonV2ConfigurationService configuration;

    public HamyonRequestService(
            JdbcTemplate jdbc,
            HamyonPaymentRepository repository,
            HamyonV2OrderGuard orderGuard,
            HamyonV2ConfigurationService configuration) {

        this.jdbc = jdbc;
        this.repository = repository;
        this.orderGuard = orderGuard;
        this.configuration = configuration;
    }

    @Transactional
    public HamyonPayment request(
            UUID userId,
            UUID orderId,
            UUID idempotencyKey,
            BigDecimal requestedAmount) {

        if (!configuration.enabled()) {
            throw error("configurationMissing");
        }

        if (userId == null || orderId == null
                || idempotencyKey == null) {
            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "request.invalid");
        }

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        var existing = repository.findByIdempotency(
                orderId, userId, idempotencyKey);

        if (existing.isPresent()) {
            var payment = existing.get();

            if (requestedAmount != null
                    && payment.amount()
                            .compareTo(requestedAmount) != 0) {

                throw new AuthException(
                        HttpStatus.CONFLICT,
                        "payment.prepare.idempotency");
            }

            return payment;
        }

        if (!HamyonRetryPolicy.schemaReady(jdbc)) {
            throw error("create.attemptPending");
        }

        BigDecimal amount = orderGuard.validate(
                userId, orderId, requestedAmount);

        try (var config = configuration.load(amount)) {

            boolean legacyBlocked = Boolean.TRUE.equals(
                    jdbc.queryForObject("""
                    SELECT hamyon_v2_legacy_blocks_retry(?, ?, ?, ?)
                    """, Boolean.class,
                    orderId, amount,
                    config.shopId(),
                    config.destinationAccountId()));

            if (legacyBlocked) {
                throw new AuthException(
                        HttpStatus.CONFLICT,
                        "payment.prepare.unavailable");
            }

            boolean active = Boolean.TRUE.equals(
                    jdbc.queryForObject("""
                    SELECT EXISTS (
                        SELECT 1
                        FROM hamyon_v2_payments h
                        WHERE order_id = ?
                        AND (
                            state IN (
                                'WAITING','RESERVED',
                                'CREATING','PENDING',
                                'UNKNOWN','EXPIRED',
                                'PAID','REVIEW','CONFIRMED'
                            )
                            OR reconciliation_required
                        )
                        AND (
                    """ + HamyonRetryPolicy.VERIFIED_CANCEL + """
                        ) IS NOT TRUE
                    )
                    """, Boolean.class, orderId));

            if (active) {
                throw new AuthException(
                        HttpStatus.CONFLICT,
                        "payment.prepare.unavailable");
            }

            var previous = jdbc.query("""
                    SELECT h.amount FROM hamyon_v2_payments h
                    WHERE h.order_id = ? AND (
                    """ + HamyonRetryPolicy.VERIFIED_CANCEL + """
                    ) ORDER BY h.queue_seq DESC LIMIT 1
                    """, (rs, row) -> rs.getBigDecimal(1), orderId);

            if (!previous.isEmpty()) {
                if (amount.compareTo(previous.get(0)) != 0) {
                    throw new AuthException(HttpStatus.CONFLICT,
                            "payment.prepare.amount");
                }
            }

            UUID id = UUID.randomUUID();

            jdbc.update("""
                    INSERT INTO hamyon_v2_payments (
                        id, order_id, user_id,
                        idempotency_key, shop_id,
                        destination_account_id, bank_card_id,
                        amount, currency, state
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'UZS', 'WAITING')
                    """,
                    id, orderId, userId,
                    idempotencyKey,
                    config.shopId(),
                    config.destinationAccountId(),
                    config.cardId(),
                    amount);

            jdbc.update("""
                    INSERT INTO hamyon_v2_events (
                        payment_id, event_type, new_state
                    )
                    VALUES (?, 'PAYMENT_REQUESTED', 'WAITING')
                    """, id);

            repository.advanceQueue();

            return repository.findOwned(
                    id, orderId, userId)
                    .orElseThrow();
        }
    }

    private static AuthException error(String code) {
        return new AuthException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "payment.hamyon." + code);
    }
}
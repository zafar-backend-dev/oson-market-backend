package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.payment.hamyon.model.HamyonPayment;
import uz.osonmarket.payment.hamyon.model.HamyonPaymentState;
import uz.osonmarket.payment.hamyon.repository.HamyonPaymentRepository;

@Service
public class HamyonV2CreationService {

    private final HamyonPaymentRepository repository;
    private final HamyonV2OrderGuard orderGuard;
    private final HamyonV2ConfigurationService configuration;
    private final HamyonApiClient client;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    public HamyonV2CreationService(
            HamyonPaymentRepository repository,
            HamyonV2OrderGuard orderGuard,
            HamyonV2ConfigurationService configuration,
            HamyonApiClient client,
            JdbcTemplate jdbc,
            PlatformTransactionManager manager) {

        this.repository = repository;
        this.orderGuard = orderGuard;
        this.configuration = configuration;
        this.client = client;
        this.jdbc = jdbc;
        this.transaction = new TransactionTemplate(manager);
    }

    @Transactional(propagation = Propagation.NEVER)
    public Instructions create(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        if (!configuration.enabled() || !HamyonRetryPolicy.schemaReady(jdbc)) {
            throw error("configurationMissing");
        }

        Reservation reservation = Objects.requireNonNull(
                transaction.execute(tx ->
                        reserve(owner, orderId, attemptId)));

        try (var config = reservation.config()) {

            var payment = reservation.payment();

            // HAMYON RECOVERY 1.5.3
            // No external create request has been invoked here.
            try {
                client.verifyCreateConnectivity();
            } catch (RuntimeException failure) {

                Boolean released = transaction.execute(tx ->
                        repository.failBeforeDispatch(payment.id()));

                if (!Boolean.TRUE.equals(released)) {
                    throw error("attemptPending");
                }

                if (failure instanceof AuthException safe) {
                    throw safe;
                }

                throw HamyonApiClient.error(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "unavailable");
            }

            // Once create is invoked, ambiguous failures must
            // retain the existing financial safety protection.
            try {
                var created = client.create(
                        config.shopId(),
                        config.shopKey(),
                        payment.amount(),
                        payment.id(),
                        config.cardNumber(),
                        PaymentMethodCode.valueOf(
                                config.provider()));

                Instant deadline = created.expiresAt();

                Instant maximum = reservation.claimedAt()
                        .plusSeconds(300);

                if (deadline.isAfter(maximum)) {
                    deadline = maximum;
                }

                final Instant expiry = deadline;

                Boolean saved = transaction.execute(tx -> {

                    int changed = jdbc.update("""
                            UPDATE hamyon_v2_payments
                            SET state = 'PENDING',
                                provider_payment_id = ?,
                                expires_at = ?,
                                reconciliation_required = TRUE,
                                updated_at = clock_timestamp()
                            WHERE id = ?
                              AND state = 'CREATING'
                              AND provider_payment_id IS NULL
                            """,
                            created.paymentId(),
                            Timestamp.from(expiry),
                            payment.id());

                    if (changed != 1) {
                        return false;
                    }

                    jdbc.update("""
                            INSERT INTO hamyon_v2_events (
                                payment_id,
                                event_type,
                                previous_state,
                                new_state
                            )
                            VALUES (
                                ?, 'PROVIDER_CREATED',
                                'CREATING', 'PENDING'
                            )
                            """, payment.id());

                    return true;
                });

                if (!Boolean.TRUE.equals(saved)
                        || !expiry.isAfter(Instant.now())) {
                    throw error("attemptPending");
                }

                return new Instructions(
                        payment.id(),
                        payment.amount(),
                        "UZS",
                        config.provider(),
                        config.cardNumber(),
                        config.holderName(),
                        config.bankName(),
                        expiry,
                        Instant.now());

            } catch (RuntimeException failure) {

                try {
                    transaction.executeWithoutResult(tx ->
                            repository.transition(
                                    payment.id(),
                                    HamyonPaymentState.CREATING,
                                    HamyonPaymentState.UNKNOWN));
                } catch (RuntimeException ignored) {
                    // CREATING remains blocked.
                }

                if (failure instanceof AuthException safe) {
                    throw safe;
                }

                throw error("attemptPending");
            }
        }
    }

    private Reservation reserve(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        jdbc.execute(
                "SELECT pg_advisory_xact_lock(20270107, 541)");

        var payment = repository.findOwned(
                attemptId, orderId, owner)
                .orElseThrow(() -> new AuthException(
                        HttpStatus.NOT_FOUND,
                        "payment.hamyon.create.attemptPending"));

        if (payment.state() != HamyonPaymentState.RESERVED) {
            throw error("attemptPending");
        }

        orderGuard.validate(
                owner, orderId, payment.amount());

        var config = configuration.load(payment.amount());

        try {
            if (!config.shopId().equals(payment.shopId())
                    || !config.destinationAccountId().equals(
                            payment.destinationAccountId())) {

                throw error("configurationMissing");
            }

            String blocked = jdbc.queryForObject(
                    "SELECT hamyon_v2_queue_block_reason(?)",
                    String.class, attemptId);
            if (blocked != null) {
                throw error("attemptPending");
            }

            if (!repository.claimCreation(
                    attemptId, orderId, owner, config.cardId())) {

                throw error("attemptPending");
            }

            return new Reservation(
                    payment, config, Instant.now());

        } catch (RuntimeException failure) {
            config.close();
            throw failure;
        }
    }

    private static AuthException error(String code) {
        return new AuthException(
                HttpStatus.CONFLICT,
                "payment.hamyon.create." + code);
    }

    private record Reservation(
            HamyonPayment payment,
            HamyonV2ConfigurationService.Configuration config,
            Instant claimedAt) {

        @Override
        public String toString() {
            return "HamyonV2Reservation";
        }
    }

    public record Instructions(
            UUID attemptId,
            BigDecimal amount,
            String currency,
            String provider,
            String cardNumber,
            String holderName,
            String bankName,
            Instant expiresAt,
            Instant serverTime) {

        @Override
        public String toString() {
            return "HamyonV2Instructions";
        }
    }
}
package uz.osonmarket.payment;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import uz.osonmarket.auth.api.AuthException;

@RestController
@RequestMapping("/api/orders/{orderId}/payment/hamyon/attempts")
class HamyonCustomerPaymentController {

    private final HamyonPaymentCreationService payments;
    private final HamyonPaymentStatusService providerStatus;

    private final HamyonV2CustomerService v2;
    private final HamyonV2CreationService v2Creation;
    private final HamyonV2RestoreService v2Restore;
    private final HamyonV2ConfigurationService configuration;
    private final JdbcTemplate jdbc;

    HamyonCustomerPaymentController(
            HamyonPaymentCreationService payments,
            HamyonPaymentStatusService providerStatus,
            HamyonV2CustomerService v2,
            HamyonV2CreationService v2Creation,
            HamyonV2RestoreService v2Restore,
            HamyonV2ConfigurationService configuration,
            JdbcTemplate jdbc) {

        this.payments = payments;
        this.providerStatus = providerStatus;
        this.v2 = v2;
        this.v2Creation = v2Creation;
        this.v2Restore = v2Restore;
        this.configuration = configuration;
        this.jdbc = jdbc;
    }

    @PostMapping
    public ResponseEntity<?> request(
            @PathVariable UUID orderId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader("Idempotency-Key") UUID key) {

        UUID userId = owner(jwt);

        if (configuration.enabled()) {
            return privateResponse(
                    HttpStatus.OK,
                    v2.request(userId, orderId, key));
        }

        return privateResponse(
                HttpStatus.OK,
                payments.request(userId, orderId, key));
    }

    @GetMapping("/{attemptId}")
    public ResponseEntity<?> status(
            @PathVariable UUID orderId,
            @PathVariable UUID attemptId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = owner(jwt);

        if (isV2(userId, orderId, attemptId)) {
            return privateResponse(
                    HttpStatus.OK,
                    v2.status(userId, orderId, attemptId));
        }

        return privateResponse(
                HttpStatus.OK,
                payments.status(userId, orderId, attemptId));
    }

    @PostMapping("/{attemptId}/instructions")
    public ResponseEntity<?> instructions(
            @PathVariable UUID orderId,
            @PathVariable UUID attemptId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = owner(jwt);

        if (isV2(userId, orderId, attemptId)) {

            try {

                var current = v2.status(
                        userId, orderId, attemptId);

                var result = "OPEN".equals(current.state())
                        ? v2Restore.restore(
                                userId, orderId, attemptId)
                        : v2Creation.create(
                                userId, orderId, attemptId);

                return privateResponse(
                        HttpStatus.OK,
                        new Instructions(
                                result.attemptId(),
                                result.amount(),
                                result.currency(),
                                PaymentMethodCode.valueOf(
                                        result.provider()),
                                maskCardNumber(result.cardNumber()),
                                result.holderName(),
                                result.bankName(),
                                result.expiresAt(),
                                result.serverTime()));

            } catch (AuthException ex) {

                if (ex.status() != HttpStatus.CONFLICT) {
                    throw ex;
                }

                return privateResponse(
                        HttpStatus.CONFLICT,
                        v2.status(
                                userId, orderId, attemptId));
            }
        }

        if (configuration.enabled()) {

            throw new AuthException(
                    HttpStatus.CONFLICT,
                    "payment.hamyon.create.attemptPending");
        }

        try {

            var result = payments.create(
                    userId, orderId, attemptId);

            return privateResponse(
                    HttpStatus.OK,
                    new Instructions(
                            result.attemptId(),
                            result.amount(),
                            "UZS",
                            result.provider(),
                            result.cardNumber(),
                            result.holderName(),
                            result.bankName(),
                            result.expiresAt(),
                            Instant.now()));

        } catch (AuthException ex) {

            if (ex.status() != HttpStatus.CONFLICT) {
                throw ex;
            }

            return privateResponse(
                    HttpStatus.CONFLICT,
                    payments.status(
                            userId, orderId, attemptId));
        }
    }

    @DeleteMapping("/{attemptId}/queue")
    public ResponseEntity<?> leave(
            @PathVariable UUID orderId,
            @PathVariable UUID attemptId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = owner(jwt);

        if (isV2(userId, orderId, attemptId)) {
            return privateResponse(
                    HttpStatus.OK,
                    v2.leave(userId, orderId, attemptId));
        }

        return privateResponse(
                HttpStatus.OK,
                payments.leave(userId, orderId, attemptId));
    }

    @PostMapping("/{attemptId}/cancel")
    public void cancel(
            @PathVariable UUID orderId,
            @PathVariable UUID attemptId,
            @AuthenticationPrincipal Jwt jwt) {

        UUID userId = owner(jwt);

        if (isV2(userId, orderId, attemptId)) {
            v2.cancel(userId, orderId, attemptId);
            return;
        }

        providerStatus.cancel(
                userId, orderId, attemptId);
    }

    private boolean isV2(
            UUID owner,
            UUID orderId,
            UUID attemptId) {

        boolean installed = Boolean.TRUE.equals(
                jdbc.queryForObject("""
                        SELECT to_regclass(
                            'hamyon_v2_payments'
                        ) IS NOT NULL
                        """, Boolean.class));

        if (!installed) {
            return false;
        }

        return Boolean.TRUE.equals(
                jdbc.queryForObject("""
                        SELECT EXISTS (
                            SELECT 1
                            FROM hamyon_v2_payments
                            WHERE id = ?
                              AND order_id = ?
                              AND user_id = ?
                        )
                        """,
                        Boolean.class,
                        attemptId, orderId, owner));
    }

    private static UUID owner(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private static <T> ResponseEntity<T> privateResponse(
            HttpStatus status, T body) {

        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .body(body);
    }

    record Instructions(
            UUID attemptId,
            @JsonFormat(shape = JsonFormat.Shape.STRING)
            BigDecimal amount,
            String currency,
            PaymentMethodCode provider,
            String cardNumber,
            String holderName,
            String bankName,
            Instant expiresAt,
            Instant serverTime) {

        @Override
        public String toString() {
            return "HamyonCustomerInstructions";
        }
    }

    private static String maskCardNumber(String number) {
        if (number == null || !number.matches("[0-9]{16}")) {
            throw new IllegalStateException("Invalid card number");
        }
        return "**** **** **** " + number.substring(12);
    }
}
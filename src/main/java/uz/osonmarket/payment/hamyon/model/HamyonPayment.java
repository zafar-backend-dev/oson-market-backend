package uz.osonmarket.payment.hamyon.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record HamyonPayment(
        UUID id,
        UUID orderId,
        UUID userId,
        UUID idempotencyKey,
        String shopId,
        UUID destinationAccountId,
        BigDecimal amount,
        String currency,
        long queueSequence,
        HamyonPaymentState state,
        String providerPaymentId,
        String providerStatus,
        Instant reservedUntil,
        Instant expiresAt,
        boolean reconciliationRequired,
        Instant createdAt,
        Instant updatedAt
) {}
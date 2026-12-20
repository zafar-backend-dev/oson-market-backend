package uz.osonmarket.payment.hamyon.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import uz.osonmarket.payment.hamyon.model.HamyonProviderState;

public record HamyonStatusResponse(
        String paymentId,
        UUID orderId,
        String shopId,
        BigDecimal amount,
        HamyonProviderState state,
        Instant createdAt,
        Instant paidAt
) {}
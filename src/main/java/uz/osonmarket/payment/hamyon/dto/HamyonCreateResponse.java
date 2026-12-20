package uz.osonmarket.payment.hamyon.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record HamyonCreateResponse(
        String paymentId,
        UUID orderId,
        BigDecimal amount,
        String cardNumber,
        Instant expiresAt
) {
    @Override
    public String toString() {
        return "HamyonCreateResponse";
    }
}
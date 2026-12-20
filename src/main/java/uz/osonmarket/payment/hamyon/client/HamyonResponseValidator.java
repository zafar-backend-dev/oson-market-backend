package uz.osonmarket.payment.hamyon.client;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import uz.osonmarket.payment.hamyon.dto.HamyonStatusResponse;
import uz.osonmarket.payment.hamyon.model.HamyonProviderState;

public final class HamyonResponseValidator {

    private HamyonResponseValidator() {}

    public static HamyonStatusResponse status(
            JsonNode json,
            String expectedPaymentId,
            UUID expectedOrderId,
            String expectedShopId,
            BigDecimal expectedAmount) {

        String paymentId = required(json, "payment_id");
        UUID orderId = UUID.fromString(required(json, "order_id"));
        String shopId = required(json, "shop_id");
        BigDecimal amount = new BigDecimal(required(json, "amount"));

        if (!paymentId.equals(expectedPaymentId)
                || !orderId.equals(expectedOrderId)
                || !shopId.equals(expectedShopId)
                || amount.signum() <= 0
                || amount.compareTo(expectedAmount) != 0) {
            throw new IllegalStateException("Hamyon payment mismatch");
        }

        HamyonProviderState state = switch (required(json, "status")) {
            case "pending" -> HamyonProviderState.PENDING;
            case "paid" -> HamyonProviderState.PAID;
            case "cancel" -> HamyonProviderState.CANCELLED;
            default -> throw new IllegalStateException(
                    "Unknown Hamyon status");
        };

        Instant createdAt = timestamp(required(json, "created_at"));

        Instant paidAt = json.hasNonNull("paid_at")
                ? timestamp(required(json, "paid_at"))
                : null;

        if (state == HamyonProviderState.PAID) {
            if (paidAt == null || paidAt.isBefore(createdAt)) {
                throw new IllegalStateException(
                        "Invalid Hamyon paid_at");
            }
        } else if (paidAt != null) {
            throw new IllegalStateException(
                    "Unexpected Hamyon paid_at");
        }

        Instant limit = Instant.now().plusSeconds(30);

        if (createdAt.isAfter(limit)
                || (paidAt != null && paidAt.isAfter(limit))) {
            throw new IllegalStateException(
                    "Invalid Hamyon timestamp");
        }

        return new HamyonStatusResponse(
                paymentId,
                orderId,
                shopId,
                amount,
                state,
                createdAt,
                paidAt);
    }

    private static String required(JsonNode json, String field) {
        if (json == null || !json.isObject()) {
            throw new IllegalStateException(
                    "Invalid Hamyon response");
        }

        JsonNode value = json.get(field);

        if (value == null || value.isNull()
                || (!value.isTextual() && !value.isNumber())
                || value.asText().isBlank()) {
            throw new IllegalStateException(
                    "Missing Hamyon field: " + field);
        }

        return value.asText();
    }

    private static Instant timestamp(String value) {
        if (value.matches("[0-9]+")) {
            return Instant.ofEpochSecond(Long.parseLong(value));
        }

        return Instant.parse(value);
    }
}
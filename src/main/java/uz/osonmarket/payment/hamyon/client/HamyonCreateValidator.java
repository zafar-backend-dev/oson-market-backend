package uz.osonmarket.payment.hamyon.client;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import uz.osonmarket.payment.hamyon.dto.HamyonCreateResponse;

public final class HamyonCreateValidator {

    private HamyonCreateValidator() {}

    public static HamyonCreateResponse validate(
            JsonNode json,
            UUID expectedOrderId,
            BigDecimal expectedAmount,
            String expectedCard,
            Instant requestedAt,
            Instant providerExpiresAt) {

        if (json == null || !json.isObject()
                || expectedOrderId == null
                || expectedAmount == null
                || expectedAmount.signum() <= 0
                || requestedAt == null
                || providerExpiresAt == null) {
            throw invalid();
        }

        String paymentId = required(json, "payment_id");

        if (!paymentId.matches("[a-zA-Z0-9_-]{1,128}")) {
            throw invalid();
        }

        String card = normalize(required(json, "card"));

        if (!card.equals(normalize(expectedCard))) {
            throw new IllegalStateException(
                    "Hamyon destination mismatch");
        }

        if (json.hasNonNull("amount")) {
            BigDecimal amount = new BigDecimal(
                    required(json, "amount"));

            if (amount.compareTo(expectedAmount) != 0) {
                throw invalid();
            }
        }

        if (json.hasNonNull("order_id")) {
            UUID orderId = UUID.fromString(
                    required(json, "order_id"));

            if (!orderId.equals(expectedOrderId)) {
                throw invalid();
            }
        }

        Instant localLimit = requestedAt.plusSeconds(300);

        Instant expiresAt = providerExpiresAt.isBefore(localLimit)
                ? providerExpiresAt
                : localLimit;

        if (!expiresAt.isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "Hamyon payment already expired");
        }

        return new HamyonCreateResponse(
                paymentId,
                expectedOrderId,
                expectedAmount,
                card,
                expiresAt);
    }

    private static String required(
            JsonNode json, String field) {

        JsonNode value = json.get(field);

        if (value == null || value.isNull()
                || (!value.isTextual() && !value.isNumber())
                || value.asText().isBlank()) {
            throw invalid();
        }

        return value.asText();
    }

    private static String normalize(String card) {
        if (card == null) {
            throw invalid();
        }

        String result = card.replaceAll("[\\s-]", "");

        if (!result.matches("[0-9]{16}")) {
            throw invalid();
        }

        return result;
    }

    private static IllegalStateException invalid() {
        return new IllegalStateException(
                "Invalid Hamyon create response");
    }
}
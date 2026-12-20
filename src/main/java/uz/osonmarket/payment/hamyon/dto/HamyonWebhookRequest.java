package uz.osonmarket.payment.hamyon.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record HamyonWebhookRequest(
        String shopId,
        String paymentId,
        UUID orderId,
        String rawAmount,
        BigDecimal amount,
        String signature,
        String status
) {

    public static HamyonWebhookRequest parse(
            Map<String, List<String>> form,
            boolean complete) {

        String shopId = required(form, "shop_id");
        String paymentId = required(form, "payment_id");
        String rawOrderId = required(form, "order_id");
        String rawAmount = required(form, "amount");
        String signature = required(form, "sign");

        if (!rawAmount.matches("[0-9]{1,17}(\\.[0-9]{1,2})?")
                || !signature.matches("[a-fA-F0-9]{32}")) {
            throw invalid();
        }

        UUID orderId = UUID.fromString(rawOrderId);

        if (!orderId.toString().equalsIgnoreCase(rawOrderId)) {
            throw invalid();
        }

        BigDecimal amount = new BigDecimal(rawAmount);

        if (amount.signum() <= 0) {
            throw invalid();
        }

        String status = form.containsKey("status")
                ? required(form, "status")
                : null;

        if (complete) {
            if (!"paid".equals(status)
                    && !"cancel".equals(status)) {
                throw invalid();
            }
        } else if (status != null
                && !"prepare".equals(status)
                && !"pending".equals(status)) {
            throw invalid();
        }

        return new HamyonWebhookRequest(
                shopId, paymentId, orderId,
                rawAmount, amount, signature, status);
    }

    private static String required(
            Map<String, List<String>> form,
            String name) {

        List<String> values = form.get(name);

        if (values == null || values.size() != 1
                || values.get(0) == null
                || values.get(0).isBlank()
                || values.get(0).length() > 256) {
            throw invalid();
        }

        return values.get(0);
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException(
                "Invalid Hamyon webhook");
    }

    @Override
    public String toString() {
        return "HamyonWebhookRequest";
    }
}
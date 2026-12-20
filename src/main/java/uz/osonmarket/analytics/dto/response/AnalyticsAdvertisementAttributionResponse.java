package uz.osonmarket.analytics.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record AnalyticsAdvertisementAttributionResponse(
    UUID advertisementId,
    String currency,
    long attributedOrders,
    long fullyPaidOrders,
    long partiallyPaidOrders,
    long cancelledOrders,
    long completedOrders,
    long currencyMismatchOrders,
    BigDecimal orderValue,
    BigDecimal capturedAmount,
    BigDecimal refundedAmount,
    BigDecimal netReceivedAmount
) {}
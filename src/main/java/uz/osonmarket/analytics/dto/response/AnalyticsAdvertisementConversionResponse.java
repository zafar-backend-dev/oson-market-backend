package uz.osonmarket.analytics.dto.response;

import java.math.BigDecimal;

public record AnalyticsAdvertisementConversionResponse(
    long verifiedClicks,
    long matureClicks,
    long pendingClicks,
    long convertedClicks,
    long attributedOrders,
    BigDecimal conversionPercent
) {}
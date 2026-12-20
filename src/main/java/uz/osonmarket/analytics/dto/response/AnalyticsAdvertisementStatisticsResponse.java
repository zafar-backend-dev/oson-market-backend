package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.math.BigDecimal;

public record AnalyticsAdvertisementStatisticsResponse(
    UUID advertisementId,
    String channel,
    String placement,
    String day,
    long views,
    long uniqueViewers,
    long clicks,
    long uniqueClickers,
    long totalViewDurationMs,
    long closed,
    long videoStarted,
    long videoCompleted,
    BigDecimal ctrPercent,
    BigDecimal averageViewDurationMs,
    BigDecimal videoCompletionRatioPercent
) {
}
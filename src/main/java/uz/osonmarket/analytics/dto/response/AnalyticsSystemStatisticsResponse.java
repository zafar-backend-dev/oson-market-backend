package uz.osonmarket.analytics.dto.response;

import java.math.BigDecimal;

public record AnalyticsSystemStatisticsResponse(
        String day,
        String channel,
        long uniqueSubjects,
        long uniqueSessions,
        long apiErrors,
        long uiErrors,
        long pageLoadSamples,
        BigDecimal averageLoadMs,
        Long minimumLoadMs,
        Long maximumLoadMs,
        BigDecimal p50LoadMs,
        BigDecimal p95LoadMs,
        BigDecimal p99LoadMs
) {
}
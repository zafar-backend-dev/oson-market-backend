package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsProductReportPage(
        List<AnalyticsProductStatisticsResponse> products,
        int page,
        int size,
        boolean hasMore) {
}
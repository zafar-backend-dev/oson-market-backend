package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsCategoryReportPage(
        List<AnalyticsCategoryStatisticsResponse> categories,
        int page,
        int size,
        boolean hasMore) {
}
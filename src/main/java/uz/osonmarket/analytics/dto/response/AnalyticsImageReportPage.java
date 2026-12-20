package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsImageReportPage(
        List<AnalyticsImageStatisticsResponse> images,
        int page,
        int size,
        boolean hasMore) {
}
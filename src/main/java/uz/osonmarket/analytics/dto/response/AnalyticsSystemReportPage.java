package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsSystemReportPage(
        AnalyticsSystemStatisticsResponse summary,
        List<AnalyticsSystemStatisticsResponse> channels,
        List<AnalyticsSystemStatisticsResponse> daily,
        int page,
        int size,
        boolean hasMore,
        boolean serverEventsAvailable,
        boolean serverEventsConfigured,
        boolean serverEventsIncluded,
        String reportingTimeZone
) {
}
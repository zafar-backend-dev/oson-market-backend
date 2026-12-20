package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsAuthReportPage(
        AnalyticsAuthStatisticsResponse summary,
        List<AnalyticsAuthStatisticsResponse> channels,
        List<AnalyticsAuthStatisticsResponse> daily,
        int page,
        int size,
        boolean hasMore,
        boolean serverEventsAvailable,
        boolean serverEventsConfigured,
        boolean serverEventsIncluded,
        String reportingTimeZone
) {
}
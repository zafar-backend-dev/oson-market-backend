package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsProfileReportPage(
        AnalyticsProfileStatisticsResponse summary,
        List<AnalyticsProfileStatisticsResponse> channels,
        List<AnalyticsProfileStatisticsResponse> daily,
        int page,
        int size,
        boolean hasMore,
        boolean serverEventsAvailable,
        boolean serverEventsConfigured,
        boolean serverEventsIncluded,
        String reportingTimeZone
) {
}
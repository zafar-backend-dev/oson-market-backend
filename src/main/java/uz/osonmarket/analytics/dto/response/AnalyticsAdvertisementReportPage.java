package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsAdvertisementReportPage(
    AnalyticsAdvertisementStatisticsResponse summary,
    List<AnalyticsAdvertisementStatisticsResponse> campaigns,
    List<AnalyticsAdvertisementStatisticsResponse> channels,
    List<AnalyticsAdvertisementStatisticsResponse> placements,
    List<AnalyticsAdvertisementStatisticsResponse> daily,
    int page,
    int size,
    boolean hasMore,
    boolean schemaAvailable,
    boolean ingestionConfigured,
    String reportingTimeZone
) {
}
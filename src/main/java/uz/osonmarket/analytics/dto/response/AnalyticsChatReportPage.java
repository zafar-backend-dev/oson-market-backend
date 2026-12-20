package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsChatReportPage(
    AnalyticsChatStatisticsResponse summary,
    List<AnalyticsChatStatisticsResponse> products,
    int page,
    int size,
    boolean hasMore,
    boolean serverEventsIncluded,
    boolean serverProductAttributionAvailable
) {
}
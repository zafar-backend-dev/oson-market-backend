package uz.osonmarket.analytics.dto.response;

public record AnalyticsSearchStatisticsResponse(
        long totalSearches,
        long uniqueSubjects,
        long successfulSearches,
        long emptySearches,
        long pendingSearches,
        long searchesWithClicks,
        long totalResultClicks,
        long searchStarts,
        long searchClears,
        long searchAbandonments,
        long repeatedSearchEvents,
        double clickThroughRate,
        double emptySearchRate) {
}
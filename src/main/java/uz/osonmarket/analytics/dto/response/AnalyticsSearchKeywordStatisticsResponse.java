package uz.osonmarket.analytics.dto.response;

import java.time.Instant;

public record AnalyticsSearchKeywordStatisticsResponse(
        String catalogKeyword,
        long searchCount,
        long uniqueSubjects,
        long successfulSearches,
        long emptySearches,
        long searchesWithClicks,
        long totalResultClicks,
        Instant firstSearchedAt,
        Instant lastSearchedAt) {
}
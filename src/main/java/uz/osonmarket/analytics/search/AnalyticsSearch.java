package uz.osonmarket.analytics.search;

import java.util.UUID;
import java.time.Instant;

import uz.osonmarket.analytics.enums.AnalyticsSearchStatus;

public record AnalyticsSearch(
        UUID id,
        UUID sessionId,
        String catalogKeyword,
        String language,
        Instant startedAt,
        Instant submittedAt,
        Instant completedAt,
        Integer resultCount,
        AnalyticsSearchStatus status) {
}
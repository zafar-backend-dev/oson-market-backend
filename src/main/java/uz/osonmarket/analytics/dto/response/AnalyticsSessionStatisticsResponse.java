package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsSessionStatisticsResponse(
        UUID sessionId,
        UUID subjectId,
        String channel,
        String language,
        Instant startedAt,
        Instant lastActivityAt,
        Instant endedAt,
        long observedDurationMs,
        long recordedActiveDurationMs,
        long eventCount,
        long distinctScreens,
        long pageRefreshes,
        long pullToRefreshes,
        long productOpens,
        long searchSubmissions,
        long networkDisconnects,
        long networkReconnects,
        String lastRecordedScreen) {
}
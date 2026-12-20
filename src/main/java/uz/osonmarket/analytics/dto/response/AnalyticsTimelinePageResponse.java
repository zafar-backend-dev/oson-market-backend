package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.util.List;
import java.time.Instant;

public record AnalyticsTimelinePageResponse(
        UUID subjectId,
        Instant from,
        Instant to,
        List<AnalyticsTimelineEventResponse> events,
        boolean hasMore,
        AnalyticsTimelineCursor nextCursor) {
}
package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;
import java.util.Map;

public record AnalyticsSubjectProfileResponse(
        UUID subjectId,
        UUID userId,
        Instant analyticsCreatedAt,
        boolean analyticsAllowed,
        boolean personalizationAllowed,
        Instant firstSessionAt,
        Instant lastActivityAt,
        Instant from,
        Instant to,
        long totalSessions,
        long webSessions,
        long androidSessions,
        long iosSessions,
        long totalEvents,
        long uniqueProducts,
        long uniqueImages,
        long uniqueCategories,
        long productDurationMs,
        long imageDurationMs,
        long searchCount,
        long emptySearchCount,
        Map<String, Long> eventCounts) {
}
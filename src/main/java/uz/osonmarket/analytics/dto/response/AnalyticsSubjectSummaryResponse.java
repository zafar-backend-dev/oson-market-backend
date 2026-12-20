package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsSubjectSummaryResponse(
        UUID subjectId,
        UUID userId,
        Instant createdAt,
        boolean analyticsAllowed,
        boolean personalizationAllowed,
        Instant lastActivityAt,
        long totalSessions,
        long totalEvents) {
}
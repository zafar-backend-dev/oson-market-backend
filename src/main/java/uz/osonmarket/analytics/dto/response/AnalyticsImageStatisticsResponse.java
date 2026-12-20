package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsImageStatisticsResponse(
        UUID productId,
        UUID imageId,
        UUID mediaId,
        UUID variantId,
        Integer imagePosition,
        long uniqueSubjects,
        long uniqueSessions,
        long visibleCount,
        long openCount,
        long closeCount,
        long changeCount,
        long durationMs,
        long durationSamples,
        long zoomInCount,
        long zoomOutCount,
        long swipeCount,
        long fullscreenCount,
        Instant firstInteractionAt,
        Instant lastInteractionAt) {
}
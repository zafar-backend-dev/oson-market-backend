package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;
import java.math.BigDecimal;

public record AnalyticsTimelineEventResponse(
        UUID eventId,
        UUID sessionId,
        Long sequenceNo,
        String eventType,
        String eventCategory,
        Instant occurredAt,
        Instant receivedAt,
        String channel,
        String language,
        String screenCode,
        String elementCode,
        UUID productId,
        UUID categoryId,
        UUID variantId,
        UUID imageId,
        UUID searchId,
        String catalogKeyword,
        Integer resultCount,
        Integer resultPosition,
        Long durationMs,
        Integer imagePosition,
        BigDecimal zoomLevel,
        Integer scrollPercent,
        Integer quantity,
        AnalyticsTimelineProductResponse product) {
}
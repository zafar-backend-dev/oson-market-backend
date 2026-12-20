package uz.osonmarket.analytics.dto.request;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsTimelineRequest(
        Instant from,
        Instant to,
        UUID sessionId,
        String channel,
        String eventType,
        String eventCategory,
        UUID productId,
        UUID imageId,
        UUID searchId,
        Instant cursorTime,
        UUID cursorEventId,
        int size) {
}
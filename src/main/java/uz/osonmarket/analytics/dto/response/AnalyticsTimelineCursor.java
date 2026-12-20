package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsTimelineCursor(
        Instant occurredAt,
        UUID eventId) {
}
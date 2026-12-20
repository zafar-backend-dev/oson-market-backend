package uz.osonmarket.analytics.dto.request;

import java.time.Instant;
import java.util.UUID;
import java.math.BigDecimal;

public record AnalyticsEventRequest(
        UUID eventId,
        Long sequenceNo,
        String eventType,
        Instant occurredAt,
        String screenCode,
        String elementCode,
        UUID productId,
        UUID categoryId,
        UUID variantId,
        UUID imageId,
        UUID searchId,
        Integer resultCount,
        Integer resultPosition,
        Long durationMs,
        Integer imagePosition,
        BigDecimal zoomLevel,
        Integer scrollPercent,
        Integer quantity,
        UUID advertisementId,
        String advertisementPlacement
) {
    public AnalyticsEventRequest(
            UUID eventId,
            Long sequenceNo,
            String eventType,
            Instant occurredAt,
            String screenCode,
            String elementCode,
            UUID productId,
            UUID categoryId,
            UUID variantId,
            UUID imageId,
            UUID searchId,
            Integer resultCount,
            Integer resultPosition,
            Long durationMs,
            Integer imagePosition,
            BigDecimal zoomLevel,
            Integer scrollPercent,
            Integer quantity) {

        this(
                eventId,
                sequenceNo,
                eventType,
                occurredAt,
                screenCode,
                elementCode,
                productId,
                categoryId,
                variantId,
                imageId,
                searchId,
                resultCount,
                resultPosition,
                durationMs,
                imagePosition,
                zoomLevel,
                scrollPercent,
                quantity,
                null,
                null
        );
    }
}
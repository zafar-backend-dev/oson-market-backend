package uz.osonmarket.analytics.repository;

import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;

@Repository
public class AnalyticsEventRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsEventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int[] insertBatch(
            UUID sessionId,
            List<AnalyticsEventRequest> events) {

        boolean containsAdvertisement = events.stream()
                .anyMatch(event ->
                        event.advertisementId() != null
                        || event.advertisementPlacement() != null
                        || event.eventType().startsWith(
                                "ADVERTISEMENT_"));

        if (containsAdvertisement) {
            return insertAdvertisementContextBatch(
                    sessionId, events);
        }

        return jdbc.batchUpdate("""
            INSERT INTO public.analytics_events (
                event_id,
                session_id,
                sequence_no,
                event_type,
                occurred_at,
                screen_code,
                element_code,
                product_id,
                category_id,
                variant_id,
                image_id,
                search_id,
                result_count,
                result_position,
                duration_ms,
                image_position,
                zoom_level,
                scroll_percent,
                quantity
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            ON CONFLICT DO NOTHING
            """,
            events.stream().map(event -> new Object[] {
                event.eventId(),
                sessionId,
                event.sequenceNo(),
                event.eventType(),
                OffsetDateTime.ofInstant(
                    event.occurredAt(),
                    ZoneOffset.UTC
                ),
                event.screenCode(),
                event.elementCode(),
                event.productId(),
                event.categoryId(),
                event.variantId(),
                event.imageId(),
                event.searchId(),
                event.resultCount(),
                event.resultPosition(),
                event.durationMs(),
                event.imagePosition(),
                event.zoomLevel(),
                event.scrollPercent(),
                event.quantity()
            }).toList()
        );
    }

    private int[] insertAdvertisementContextBatch(
            UUID sessionId,
            List<AnalyticsEventRequest> events) {

        return jdbc.batchUpdate("""
            INSERT INTO public.analytics_events (
                event_id,
                session_id,
                sequence_no,
                event_type,
                occurred_at,
                screen_code,
                element_code,
                product_id,
                category_id,
                variant_id,
                image_id,
                search_id,
                result_count,
                result_position,
                duration_ms,
                image_position,
                zoom_level,
                scroll_percent,
                quantity,
                advertisement_id,
                advertisement_placement
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            ON CONFLICT DO NOTHING
            """,
            events.stream().map(event -> new Object[] {
                event.eventId(),
                sessionId,
                event.sequenceNo(),
                event.eventType(),
                OffsetDateTime.ofInstant(
                    event.occurredAt(),
                    ZoneOffset.UTC
                ),
                event.screenCode(),
                event.elementCode(),
                event.productId(),
                event.categoryId(),
                event.variantId(),
                event.imageId(),
                event.searchId(),
                event.resultCount(),
                event.resultPosition(),
                event.durationMs(),
                event.imagePosition(),
                event.zoomLevel(),
                event.scrollPercent(),
                event.quantity(),
                event.advertisementId(),
                event.advertisementPlacement()
            }).toList()
        );
    }
}
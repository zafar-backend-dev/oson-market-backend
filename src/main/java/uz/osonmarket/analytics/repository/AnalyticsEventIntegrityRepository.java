package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsEventRequest;

@Repository
public class AnalyticsEventIntegrityRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsEventIntegrityRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    public boolean isExactDuplicate(
            UUID sessionId,
            AnalyticsEventRequest event) {

        return Boolean.TRUE.equals(
            jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM public.analytics_events
                    WHERE event_id = ?
                      AND session_id = ?
                      AND sequence_no = ?
                      AND event_type = ?
                      AND occurred_at = ?
                      AND screen_code IS NOT DISTINCT FROM ?
                      AND element_code IS NOT DISTINCT FROM ?
                      AND product_id IS NOT DISTINCT FROM ?
                      AND category_id IS NOT DISTINCT FROM ?
                      AND variant_id IS NOT DISTINCT FROM ?
                      AND image_id IS NOT DISTINCT FROM ?
                      AND search_id IS NOT DISTINCT FROM ?
                      AND result_count IS NOT DISTINCT FROM ?
                      AND result_position IS NOT DISTINCT FROM ?
                      AND duration_ms IS NOT DISTINCT FROM ?
                      AND image_position IS NOT DISTINCT FROM ?
                      AND zoom_level IS NOT DISTINCT FROM ?
                      AND scroll_percent IS NOT DISTINCT FROM ?
                      AND quantity IS NOT DISTINCT FROM ?
                )
                """,
                Boolean.class,
                event.eventId(),
                sessionId,
                event.sequenceNo(),
                event.eventType(),
                OffsetDateTime.ofInstant(
                    event.occurredAt(),
                    ZoneOffset.UTC),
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
            )
        );
    }
}
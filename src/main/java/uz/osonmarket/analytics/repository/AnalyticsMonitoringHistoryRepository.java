package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.time.OffsetDateTime;
import java.math.BigDecimal;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsMonitoringHistoryRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsMonitoringHistoryRepository(
            JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Activity(
        UUID eventId,
        UUID sessionId,
        String eventType,
        OffsetDateTime occurredAt,
        OffsetDateTime receivedAt,
        String channel,
        String screenCode,
        String elementCode,
        UUID productId,
        String productTitleUz,
        String productTitleRu,
        UUID categoryId,
        UUID variantId,
        String variantTitleUz,
        String variantTitleRu,
        UUID imageId,
        Integer imagePosition,
        BigDecimal zoomLevel,
        Integer scrollPercent,
        Long durationMs,
        Integer quantity,
        Integer resultCount
    ) {}

    public record HistoryPage(
        UUID userId,
        List<Activity> events,
        boolean hasMore,
        OffsetDateTime cursorTime,
        UUID cursorEventId
    ) {}

    public HistoryPage find(
            UUID userId,
            int size,
            OffsetDateTime cursorTime,
            UUID cursorEventId) {

        var sql = new StringBuilder("""
            SELECT
                e.event_id,
                e.session_id,
                e.event_type,
                e.occurred_at,
                e.received_at,
                e.channel,
                e.screen_code,
                e.element_code,
                e.product_id,
                e.category_id,
                e.variant_id,
                e.image_id,
                e.image_position,
                e.zoom_level,
                e.scroll_percent,
                e.duration_ms,
                e.quantity,
                e.result_count,
                p.product_title_uz,
                p.product_title_ru,
                p.variant_title_uz,
                p.variant_title_ru

            FROM (%s) e

            JOIN public.analytics_subjects s
                ON s.id = e.subject_id

            JOIN public.users u
                ON u.id = s.user_id

            JOIN public.analytics_consents c
                ON c.subject_id = s.id
                AND c.analytics_allowed IS TRUE
                AND c.policy_version = 1

            LEFT JOIN public.analytics_product_snapshots p
                ON p.id = e.product_snapshot_id
                AND p.session_id = e.session_id
                AND p.product_id = e.product_id

            WHERE u.id = ?
              AND u.role = 'USER'
            """.formatted(
                AnalyticsAdminEventSource.sql(jdbc)
            ));

        List<Object> args = new ArrayList<>();

        args.add(userId);

        if (cursorTime != null) {

            sql.append("""
                AND (e.occurred_at, e.event_id) < (?, ?)
                """);

            args.add(cursorTime);
            args.add(cursorEventId);
        }

        sql.append("""
            ORDER BY
                e.occurred_at DESC,
                e.event_id DESC
            LIMIT ?
            """);

        args.add(size + 1);

        var rows = jdbc.query(
            sql.toString(),
            (rs, row) -> new Activity(
                rs.getObject("event_id", UUID.class),
                rs.getObject("session_id", UUID.class),
                rs.getString("event_type"),
                rs.getObject(
                    "occurred_at",
                    OffsetDateTime.class
                ),
                rs.getObject(
                    "received_at",
                    OffsetDateTime.class
                ),
                rs.getString("channel"),
                rs.getString("screen_code"),
                rs.getString("element_code"),
                rs.getObject("product_id", UUID.class),
                rs.getString("product_title_uz"),
                rs.getString("product_title_ru"),
                rs.getObject("category_id", UUID.class),
                rs.getObject("variant_id", UUID.class),
                rs.getString("variant_title_uz"),
                rs.getString("variant_title_ru"),
                rs.getObject("image_id", UUID.class),
                rs.getObject("image_position", Integer.class),
                rs.getBigDecimal("zoom_level"),
                rs.getObject("scroll_percent", Integer.class),
                rs.getObject("duration_ms", Long.class),
                rs.getObject("quantity", Integer.class),
                rs.getObject("result_count", Integer.class)
            ),
            args.toArray()
        );

        boolean hasMore = rows.size() > size;

        List<Activity> events = List.copyOf(
            rows.subList(
                0,
                Math.min(rows.size(), size)
            )
        );

        Activity last = hasMore && !events.isEmpty()
            ? events.get(events.size() - 1)
            : null;

        return new HistoryPage(
            userId,
            events,
            hasMore,
            last == null ? null : last.occurredAt(),
            last == null ? null : last.eventId()
        );
    }
}
package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsProductReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsImageStatisticsResponse;

@Repository
public class AnalyticsAdminImageRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminImageRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    public List<AnalyticsImageStatisticsResponse> find(
            AnalyticsProductReportRequest request) {

        var args = new ArrayList<Object>();

        StringBuilder sql = new StringBuilder("""
            WITH filtered AS (
                SELECT e.*, s.subject_id

                FROM public.analytics_events e

                JOIN public.analytics_sessions s
                    ON s.id = e.session_id

                WHERE e.product_id = ?
                  AND e.image_id IS NOT NULL
                  AND e.occurred_at >= ?
                  AND e.occurred_at < ?
                  AND LEFT(e.event_type, 14) = 'PRODUCT_IMAGE_'
            """);

        args.add(request.productId());
        args.add(utc(request.from()));
        args.add(utc(request.to()));

        if (request.subjectId() != null) {
            sql.append(" AND s.subject_id = ? ");
            args.add(request.subjectId());
        }

        if (request.channel() != null) {
            sql.append(" AND s.channel = ? ");
            args.add(request.channel());
        }

        sql.append("""
            ),

            stats AS (
                SELECT
                    product_id,
                    image_id,

                    COUNT(DISTINCT subject_id)
                        AS unique_subjects,

                    COUNT(DISTINCT session_id)
                        AS unique_sessions,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_VISIBLE'
                    ) AS visible_count,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_OPENED'
                    ) AS open_count,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_CLOSED'
                    ) AS close_count,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_CHANGED'
                    ) AS change_count,

                    COALESCE(SUM(duration_ms) FILTER (
                        WHERE event_type =
                            'PRODUCT_IMAGE_VIEW_DURATION'
                    ), 0) AS duration_ms,

                    COUNT(duration_ms) FILTER (
                        WHERE event_type =
                            'PRODUCT_IMAGE_VIEW_DURATION'
                    ) AS duration_samples,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_ZOOM_IN'
                    ) AS zoom_in_count,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_ZOOM_OUT'
                    ) AS zoom_out_count,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_SWIPED'
                    ) AS swipe_count,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_FULLSCREEN'
                    ) AS fullscreen_count,

                    MIN(occurred_at) AS first_interaction_at,
                    MAX(occurred_at) AS last_interaction_at

                FROM filtered
                GROUP BY product_id, image_id
            ),

            selected AS (
                SELECT *
                FROM stats

                ORDER BY duration_ms DESC,
                         visible_count DESC,
                         image_id

                LIMIT ?
                OFFSET ?
            )

            SELECT
                a.*,
                p.image_media_id,
                p.variant_id,
                p.image_position

            FROM selected a

            LEFT JOIN LATERAL (
                SELECT
                    snapshot.image_media_id,
                    snapshot.variant_id,
                    snapshot.image_position

                FROM filtered e

                JOIN public.analytics_product_snapshots snapshot
                    ON snapshot.id = e.product_snapshot_id
                    AND snapshot.session_id = e.session_id
                    AND snapshot.product_id = e.product_id
                    AND snapshot.image_id = e.image_id

                WHERE e.product_id = a.product_id
                  AND e.image_id = a.image_id

                ORDER BY
                    e.occurred_at DESC,
                    e.event_id DESC

                LIMIT 1
            ) p ON TRUE

            ORDER BY a.duration_ms DESC,
                     a.visible_count DESC,
                     a.image_id
            """);

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            sql.toString(),
            (rs, row) -> new AnalyticsImageStatisticsResponse(
                rs.getObject("product_id", UUID.class),
                rs.getObject("image_id", UUID.class),
                rs.getObject("image_media_id", UUID.class),
                rs.getObject("variant_id", UUID.class),
                rs.getObject("image_position", Integer.class),
                rs.getLong("unique_subjects"),
                rs.getLong("unique_sessions"),
                rs.getLong("visible_count"),
                rs.getLong("open_count"),
                rs.getLong("close_count"),
                rs.getLong("change_count"),
                rs.getLong("duration_ms"),
                rs.getLong("duration_samples"),
                rs.getLong("zoom_in_count"),
                rs.getLong("zoom_out_count"),
                rs.getLong("swipe_count"),
                rs.getLong("fullscreen_count"),
                instant(rs, "first_interaction_at"),
                instant(rs, "last_interaction_at")
            ),
            args.toArray()
        );
    }

    private OffsetDateTime utc(Instant value) {
        return OffsetDateTime.ofInstant(
            value, ZoneOffset.UTC);
    }

    private Instant instant(
            ResultSet rs,
            String column) throws SQLException {

        var value = rs.getObject(
            column, OffsetDateTime.class);

        return value == null
            ? null
            : value.toInstant();
    }
}
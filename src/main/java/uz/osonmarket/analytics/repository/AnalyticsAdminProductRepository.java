package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.Instant;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsProductReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsProductStatisticsResponse;

@Repository
public class AnalyticsAdminProductRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminProductRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    public List<AnalyticsProductStatisticsResponse> find(
            AnalyticsProductReportRequest request) {

        var args = new ArrayList<Object>();

        StringBuilder sql = new StringBuilder("""
            WITH filtered AS (
                SELECT e.*, s.subject_id
                FROM public.analytics_events e

                JOIN public.analytics_sessions s
                    ON s.id = e.session_id

                WHERE e.product_id IS NOT NULL
                  AND e.occurred_at >= ?
                  AND e.occurred_at < ?
            """);

        args.add(utc(request.from()));
        args.add(utc(request.to()));

        if (request.subjectId() != null) {
            sql.append(" AND s.subject_id = ? ");
            args.add(request.subjectId());
        }

        if (request.productId() != null) {
            sql.append(" AND e.product_id = ? ");
            args.add(request.productId());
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
                    COUNT(*) AS total_events,

                    COUNT(DISTINCT subject_id)
                        AS unique_subjects,

                    COUNT(DISTINCT session_id)
                        AS unique_sessions,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMPRESSION'
                    ) AS impressions,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_OPENED'
                    ) AS opens,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_CLOSED'
                    ) AS closes,

                    COALESCE(SUM(duration_ms) FILTER (
                        WHERE event_type = 'PRODUCT_VIEW_DURATION'
                    ), 0) AS duration_ms,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_VISIBLE'
                    ) AS image_views,

                    COALESCE(SUM(duration_ms) FILTER (
                        WHERE event_type =
                            'PRODUCT_IMAGE_VIEW_DURATION'
                    ), 0) AS image_duration_ms,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_ZOOM_IN'
                    ) AS image_zoom_ins,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_ZOOM_OUT'
                    ) AS image_zoom_outs,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_IMAGE_SWIPED'
                    ) AS image_swipes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_VARIANT_SELECTED'
                    ) AS variant_selections,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_DESCRIPTION_VIEWED'
                    ) AS description_views,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_PRICE_VIEWED'
                    ) AS price_views,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_SHARED'
                    ) AS shares,

                    COUNT(*) FILTER (
                        WHERE event_type = 'FAVORITE_ADDED'
                    ) AS favorite_adds,

                    COUNT(*) FILTER (
                        WHERE event_type = 'FAVORITE_REMOVED'
                    ) AS favorite_removes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'CART_ITEM_ADDED'
                    ) AS cart_adds,

                    COUNT(*) FILTER (
                        WHERE event_type = 'CART_ITEM_REMOVED'
                    ) AS cart_removes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'SEARCH_RESULT_CLICKED'
                    ) AS search_result_clicks,

                    MIN(occurred_at) AS first_interaction_at,
                    MAX(occurred_at) AS last_interaction_at

                FROM filtered
                GROUP BY product_id
            ),

            selected AS (
                SELECT *
                FROM stats
                ORDER BY opens DESC,
                         total_events DESC,
                         product_id
                LIMIT ?
                OFFSET ?
            )

            SELECT
                a.*,
                p.product_slug,
                p.product_title_uz,
                p.product_title_ru,
                p.brand_name

            FROM selected a

            LEFT JOIN LATERAL (
                SELECT
                    snapshot.product_slug,
                    snapshot.product_title_uz,
                    snapshot.product_title_ru,
                    snapshot.brand_name

                FROM filtered e

                JOIN public.analytics_product_snapshots snapshot
                    ON snapshot.id = e.product_snapshot_id
                    AND snapshot.session_id = e.session_id
                    AND snapshot.product_id = e.product_id

                WHERE e.product_id = a.product_id

                ORDER BY
                    e.occurred_at DESC,
                    e.event_id DESC

                LIMIT 1
            ) p ON TRUE

            ORDER BY a.opens DESC,
                     a.total_events DESC,
                     a.product_id
            """);

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            sql.toString(),
            (rs, row) -> new AnalyticsProductStatisticsResponse(
                rs.getObject("product_id", UUID.class),
                rs.getString("product_slug"),
                rs.getString("product_title_uz"),
                rs.getString("product_title_ru"),
                rs.getString("brand_name"),
                rs.getLong("total_events"),
                rs.getLong("unique_subjects"),
                rs.getLong("unique_sessions"),
                rs.getLong("impressions"),
                rs.getLong("opens"),
                rs.getLong("closes"),
                rs.getLong("duration_ms"),
                rs.getLong("image_views"),
                rs.getLong("image_duration_ms"),
                rs.getLong("image_zoom_ins"),
                rs.getLong("image_zoom_outs"),
                rs.getLong("image_swipes"),
                rs.getLong("variant_selections"),
                rs.getLong("description_views"),
                rs.getLong("price_views"),
                rs.getLong("shares"),
                rs.getLong("favorite_adds"),
                rs.getLong("favorite_removes"),
                rs.getLong("cart_adds"),
                rs.getLong("cart_removes"),
                rs.getLong("search_result_clicks"),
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
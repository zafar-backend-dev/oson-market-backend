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

import uz.osonmarket.analytics.dto.request.AnalyticsCommerceReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsCommerceStageResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsCommerceProductResponse;

@Repository
public class AnalyticsAdminCommerceRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminCommerceRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    private record Query(
            StringBuilder sql,
            List<Object> args) {
    }

    private Query filtered(
            AnalyticsCommerceReportRequest request) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH filtered AS (
                SELECT e.*, s.subject_id

                FROM public.analytics_events e

                JOIN public.analytics_sessions s
                    ON s.id = e.session_id

                WHERE e.occurred_at >= ?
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

        sql.append(" ) ");

        return new Query(sql, args);
    }

    public List<AnalyticsCommerceStageResponse> stages(
            AnalyticsCommerceReportRequest request) {

        var query = filtered(request);

        query.sql().append("""
            , commerce_events AS (
                SELECT event_type, subject_id, session_id
                FROM filtered
                WHERE event_type NOT IN (
                    'ORDER_CREATED',
                    'ORDER_CANCELLED',
                    'ORDER_COMPLETED',
                    'PAYMENT_SUCCEEDED',
                    'PAYMENT_FAILED',
                    'PAYMENT_CANCELLED'
                )
            """);

        boolean serverTableExists =
                Boolean.TRUE.equals(jdbc.queryForObject(
                    "SELECT to_regclass('public.analytics_server_events') IS NOT NULL",
                    Boolean.class));

        if (serverTableExists
                && request.productId() == null
                && request.channel() == null) {

            query.sql().append("""
                UNION ALL

                SELECT
                    event_type,
                    subject_id,
                    NULL::uuid AS session_id
                FROM public.analytics_server_events
                WHERE occurred_at >= ?
                  AND occurred_at < ?
                """);

            query.args().add(utc(request.from()));
            query.args().add(utc(request.to()));

            if (request.subjectId() != null) {
                query.sql().append(" AND subject_id = ? ");
                query.args().add(request.subjectId());
            }
        }

        query.sql().append("""
            )
            , counts AS (
                SELECT
                    event_type,
                    COUNT(*) AS event_count,

                    COUNT(DISTINCT subject_id)
                        AS unique_subjects,

                    COUNT(DISTINCT session_id)
                        AS unique_sessions

                FROM commerce_events
                GROUP BY event_type
            )

            SELECT
                t.code,
                t.category,

                COALESCE(c.event_count, 0)
                    AS event_count,

                COALESCE(c.unique_subjects, 0)
                    AS unique_subjects,

                COALESCE(c.unique_sessions, 0)
                    AS unique_sessions

            FROM public.analytics_event_types t

            LEFT JOIN counts c
                ON c.event_type = t.code

            WHERE t.category IN (
                'FAVORITES',
                'CART',
                'CHECKOUT',
                'ORDER',
                'PAYMENT'
            )

            OR t.code IN (
                'PRODUCT_OPENED',
                'PRODUCT_IMPRESSION',
                'SEARCH_RESULT_CLICKED'
            )

            ORDER BY t.category, t.code
            """);

        return jdbc.query(
            query.sql().toString(),
            (rs, row) ->
                new AnalyticsCommerceStageResponse(
                    rs.getString("code"),
                    rs.getString("category"),
                    rs.getLong("event_count"),
                    rs.getLong("unique_subjects"),
                    rs.getLong("unique_sessions")
                ),
            query.args().toArray()
        );
    }

    public List<AnalyticsCommerceProductResponse> products(
            AnalyticsCommerceReportRequest request) {

        var query = filtered(request);

        query.sql().append("""
            , stats AS (
                SELECT
                    product_id,

                    COUNT(DISTINCT subject_id)
                        AS unique_subjects,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_OPENED'
                    ) AS product_opens,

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
                        WHERE event_type = 'CART_QUANTITY_CHANGED'
                    ) AS quantity_changes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'SEARCH_RESULT_CLICKED'
                    ) AS search_result_clicks,

                    MIN(occurred_at) AS first_interaction_at,
                    MAX(occurred_at) AS last_interaction_at

                FROM filtered

                WHERE product_id IS NOT NULL

                  AND event_type IN (
                    'PRODUCT_OPENED',
                    'FAVORITE_ADDED',
                    'FAVORITE_REMOVED',
                    'CART_ITEM_ADDED',
                    'CART_ITEM_REMOVED',
                    'CART_QUANTITY_CHANGED',
                    'SEARCH_RESULT_CLICKED'
                  )

                GROUP BY product_id
            ),

            selected AS (
                SELECT *
                FROM stats

                ORDER BY cart_adds DESC,
                         favorite_adds DESC,
                         product_opens DESC,
                         product_id

                LIMIT ?
                OFFSET ?
            )

            SELECT
                a.*,
                p.product_slug,
                p.product_title_uz,
                p.product_title_ru

            FROM selected a

            LEFT JOIN LATERAL (
                SELECT
                    snapshot.product_slug,
                    snapshot.product_title_uz,
                    snapshot.product_title_ru

                FROM filtered e

                JOIN public.analytics_product_snapshots snapshot
                    ON snapshot.id = e.product_snapshot_id
                    AND snapshot.session_id = e.session_id
                    AND snapshot.product_id = e.product_id

                WHERE e.product_id = a.product_id

                ORDER BY e.occurred_at DESC,
                         e.event_id DESC

                LIMIT 1
            ) p ON TRUE

            ORDER BY a.cart_adds DESC,
                     a.favorite_adds DESC,
                     a.product_opens DESC,
                     a.product_id
            """);

        query.args().add(request.size() + 1);

        query.args().add(
            (long) request.page() * request.size());

        return jdbc.query(
            query.sql().toString(),
            (rs, row) ->
                new AnalyticsCommerceProductResponse(
                    rs.getObject("product_id", UUID.class),
                    rs.getString("product_slug"),
                    rs.getString("product_title_uz"),
                    rs.getString("product_title_ru"),
                    rs.getLong("unique_subjects"),
                    rs.getLong("product_opens"),
                    rs.getLong("favorite_adds"),
                    rs.getLong("favorite_removes"),
                    rs.getLong("cart_adds"),
                    rs.getLong("cart_removes"),
                    rs.getLong("quantity_changes"),
                    rs.getLong("search_result_clicks"),
                    instant(rs, "first_interaction_at"),
                    instant(rs, "last_interaction_at")
                ),
            query.args().toArray()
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
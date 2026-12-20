package uz.osonmarket.analytics.repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsCategoryReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsCategoryStatisticsResponse;

@Repository
public class AnalyticsAdminCategoryRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminCategoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<AnalyticsCategoryStatisticsResponse> find(
            AnalyticsCategoryReportRequest request) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH filtered AS (
                SELECT e.*
                FROM public.analytics_events e
                JOIN public.analytics_sessions s
                    ON s.id = e.session_id
                WHERE e.category_id IS NOT NULL
                  AND e.occurred_at >= ?
                  AND e.occurred_at < ?
                  AND e.event_type IN (
                      'CATEGORY_OPENED',
                      'CATEGORY_VIEW_DURATION',
                      'PRODUCT_IMPRESSION',
                      'PRODUCT_OPENED'
                  )
            """);

        args.add(OffsetDateTime.ofInstant(
            request.from(), ZoneOffset.UTC));

        args.add(OffsetDateTime.ofInstant(
            request.to(), ZoneOffset.UTC));

        if (request.subjectId() != null) {
            sql.append(" AND s.subject_id = ? ");
            args.add(request.subjectId());
        }

        if (request.categoryId() != null) {
            sql.append(" AND e.category_id = ? ");
            args.add(request.categoryId());
        }

        if (request.channel() != null) {
            sql.append(" AND s.channel = ? ");
            args.add(request.channel());
        }

        sql.append("""
            )
            SELECT
                f.category_id,
                c.parent_id,
                c.slug,
                uz.name AS name_uz,
                ru.name AS name_ru,
                c.active AS category_active,
                COUNT(*) AS total_events,
                COUNT(DISTINCT f.subject_id) AS unique_subjects,
                COUNT(DISTINCT session_id) AS unique_sessions,

                COUNT(*) FILTER (
                    WHERE event_type = 'CATEGORY_OPENED'
                ) AS opens,

                COALESCE(SUM(duration_ms) FILTER (
                    WHERE event_type = 'CATEGORY_VIEW_DURATION'
                ), 0) AS duration_ms,

                COUNT(*) FILTER (
                    WHERE event_type = 'PRODUCT_IMPRESSION'
                ) AS product_impressions,

                COUNT(*) FILTER (
                    WHERE event_type = 'PRODUCT_OPENED'
                ) AS product_opens,

                COUNT(DISTINCT product_id) AS unique_products,

                MIN(occurred_at) AS first_interaction_at,
                MAX(occurred_at) AS last_interaction_at

            FROM filtered f
            LEFT JOIN public.categories c
                ON c.id = f.category_id
            LEFT JOIN public.category_translations uz
                ON uz.category_id = c.id
                AND LOWER(uz.language_code) = 'uz'
            LEFT JOIN public.category_translations ru
                ON ru.category_id = c.id
                AND LOWER(ru.language_code) = 'ru'
            GROUP BY f.category_id,
                     c.parent_id,
                     c.slug,
                     uz.name,
                     ru.name,
                     c.active

            ORDER BY opens DESC,
                     product_opens DESC,
                     total_events DESC,
                     f.category_id

            LIMIT ?
            OFFSET ?
            """);

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            sql.toString(),
            (rs, row) -> new AnalyticsCategoryStatisticsResponse(
                rs.getObject("category_id", UUID.class),
                rs.getObject("parent_id", UUID.class),
                rs.getString("slug"),
                rs.getString("name_uz"),
                rs.getString("name_ru"),
                rs.getObject("category_active", Boolean.class),
                rs.getLong("total_events"),
                rs.getLong("unique_subjects"),
                rs.getLong("unique_sessions"),
                rs.getLong("opens"),
                rs.getLong("duration_ms"),
                rs.getLong("product_impressions"),
                rs.getLong("product_opens"),
                rs.getLong("unique_products"),
                rs.getObject(
                    "first_interaction_at",
                    OffsetDateTime.class
                ).toInstant(),
                rs.getObject(
                    "last_interaction_at",
                    OffsetDateTime.class
                ).toInstant()
            ),
            args.toArray()
        );
    }
}
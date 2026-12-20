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

import uz.osonmarket.analytics.dto.request.AnalyticsSearchReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchHistoryResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchKeywordStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSearchProductClickResponse;

@Repository
public class AnalyticsAdminSearchRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminSearchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private record Query(
            StringBuilder sql,
            List<Object> args) {
    }

    private Query searchQuery(
            AnalyticsSearchReportRequest request) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH selected AS (
                SELECT
                    q.id AS search_id,
                    q.session_id,
                    s.subject_id,
                    s.channel,
                    s.language,
                    q.catalog_keyword,
                    q.submitted_at,
                    q.result_count

                FROM public.analytics_searches q

                JOIN public.analytics_sessions s
                    ON s.id = q.session_id

                WHERE q.submitted_at >= ?
                  AND q.submitted_at < ?
            """);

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

            activity AS (
                SELECT
                    e.search_id,
                    e.session_id,

                    COUNT(*) FILTER (
                        WHERE e.event_type =
                            'SEARCH_RESULT_CLICKED'
                    ) AS result_clicks,

                    COUNT(DISTINCT e.product_id) FILTER (
                        WHERE e.event_type =
                            'SEARCH_RESULT_CLICKED'
                    ) AS unique_clicked_products,

                    BOOL_OR(
                        e.event_type = 'SEARCH_CLEARED'
                    ) AS cleared,

                    BOOL_OR(
                        e.event_type = 'SEARCH_ABANDONED'
                    ) AS abandoned

                FROM public.analytics_events e

                JOIN selected q
                    ON q.search_id = e.search_id
                    AND q.session_id = e.session_id

                WHERE e.occurred_at < ?

                GROUP BY e.search_id, e.session_id
            ),

            enriched AS (
                SELECT
                    q.*,

                    COALESCE(a.result_clicks, 0)
                        AS result_clicks,

                    COALESCE(a.unique_clicked_products, 0)
                        AS unique_clicked_products,

                    COALESCE(a.cleared, FALSE)
                        AS cleared,

                    COALESCE(a.abandoned, FALSE)
                        AS abandoned

                FROM selected q

                LEFT JOIN activity a
                    ON a.search_id = q.search_id
                    AND a.session_id = q.session_id
            )
            """);

        args.add(utc(request.to()));

        return new Query(sql, args);
    }

    public AnalyticsSearchStatisticsResponse overview(
            AnalyticsSearchReportRequest request) {

        var query = searchQuery(request);

        query.sql().append("""
            , event_stats AS (
                SELECT
                    COUNT(*) FILTER (
                        WHERE e.event_type = 'SEARCH_STARTED'
                    ) AS search_starts,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'SEARCH_CLEARED'
                    ) AS search_clears,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'SEARCH_ABANDONED'
                    ) AS search_abandonments,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'SEARCH_REPEATED'
                    ) AS repeated_search_events

                FROM public.analytics_events e

                JOIN public.analytics_sessions s
                    ON s.id = e.session_id

                WHERE e.occurred_at >= ?
                  AND e.occurred_at < ?
            """);

        query.args().add(utc(request.from()));
        query.args().add(utc(request.to()));

        if (request.subjectId() != null) {

            query.sql().append(" AND s.subject_id = ? ");
            query.args().add(request.subjectId());
        }

        if (request.channel() != null) {

            query.sql().append(" AND s.channel = ? ");
            query.args().add(request.channel());
        }

        query.sql().append("""
            ),

            search_stats AS (
                SELECT
                    COUNT(*) AS total_searches,

                    COUNT(DISTINCT subject_id)
                        AS unique_subjects,

                    COUNT(*) FILTER (
                        WHERE result_count > 0
                    ) AS successful_searches,

                    COUNT(*) FILTER (
                        WHERE result_count = 0
                    ) AS empty_searches,

                    COUNT(*) FILTER (
                        WHERE result_count IS NULL
                    ) AS pending_searches,

                    COUNT(*) FILTER (
                        WHERE result_clicks > 0
                    ) AS searches_with_clicks,

                    COALESCE(SUM(result_clicks), 0)
                        AS total_result_clicks

                FROM enriched
            )

            SELECT *
            FROM search_stats
            CROSS JOIN event_stats
            """);

        return jdbc.queryForObject(
            query.sql().toString(),
            (rs, row) -> {

                long total =
                    rs.getLong("total_searches");

                long successful =
                    rs.getLong("successful_searches");

                long empty =
                    rs.getLong("empty_searches");

                long clicked =
                    rs.getLong("searches_with_clicks");

                long resolved = successful + empty;

                return new AnalyticsSearchStatisticsResponse(
                    total,
                    rs.getLong("unique_subjects"),
                    successful,
                    empty,
                    rs.getLong("pending_searches"),
                    clicked,
                    rs.getLong("total_result_clicks"),
                    rs.getLong("search_starts"),
                    rs.getLong("search_clears"),
                    rs.getLong("search_abandonments"),
                    rs.getLong("repeated_search_events"),
                    total == 0
                        ? 0.0
                        : clicked * 100.0 / total,
                    resolved == 0
                        ? 0.0
                        : empty * 100.0 / resolved
                );
            },
            query.args().toArray()
        );
    }

    public List<AnalyticsSearchHistoryResponse> history(
            AnalyticsSearchReportRequest request) {

        var query = searchQuery(request);

        query.sql().append("""
            SELECT *
            FROM enriched

            ORDER BY submitted_at DESC,
                     search_id DESC

            LIMIT ?
            OFFSET ?
            """);

        paginate(query, request);

        return jdbc.query(
            query.sql().toString(),
            (rs, row) -> new AnalyticsSearchHistoryResponse(
                uuid(rs, "search_id"),
                uuid(rs, "subject_id"),
                uuid(rs, "session_id"),
                rs.getString("channel"),
                rs.getString("language"),
                rs.getString("catalog_keyword"),
                instant(rs, "submitted_at"),
                rs.getObject("result_count", Integer.class),
                rs.getLong("result_clicks"),
                rs.getLong("unique_clicked_products"),
                rs.getBoolean("cleared"),
                rs.getBoolean("abandoned")
            ),
            query.args().toArray()
        );
    }

    public List<AnalyticsSearchKeywordStatisticsResponse> keywords(
            AnalyticsSearchReportRequest request) {

        var query = searchQuery(request);

        query.sql().append("""
            SELECT
                catalog_keyword,
                COUNT(*) AS search_count,

                COUNT(DISTINCT subject_id)
                    AS unique_subjects,

                COUNT(*) FILTER (
                    WHERE result_count > 0
                ) AS successful_searches,

                COUNT(*) FILTER (
                    WHERE result_count = 0
                ) AS empty_searches,

                COUNT(*) FILTER (
                    WHERE result_clicks > 0
                ) AS searches_with_clicks,

                COALESCE(SUM(result_clicks), 0)
                    AS total_result_clicks,

                MIN(submitted_at) AS first_searched_at,
                MAX(submitted_at) AS last_searched_at

            FROM enriched

            WHERE catalog_keyword IS NOT NULL
              AND catalog_keyword <> ''

            GROUP BY catalog_keyword

            ORDER BY search_count DESC,
                     catalog_keyword

            LIMIT ?
            OFFSET ?
            """);

        paginate(query, request);

        return jdbc.query(
            query.sql().toString(),
            (rs, row) ->
                new AnalyticsSearchKeywordStatisticsResponse(
                    rs.getString("catalog_keyword"),
                    rs.getLong("search_count"),
                    rs.getLong("unique_subjects"),
                    rs.getLong("successful_searches"),
                    rs.getLong("empty_searches"),
                    rs.getLong("searches_with_clicks"),
                    rs.getLong("total_result_clicks"),
                    instant(rs, "first_searched_at"),
                    instant(rs, "last_searched_at")
                ),
            query.args().toArray()
        );
    }

    public List<AnalyticsSearchProductClickResponse> clicks(
            AnalyticsSearchReportRequest request,
            UUID searchId) {

        var query = searchQuery(request);

        query.sql().append("""
            SELECT
                e.event_id,
                e.search_id,
                e.product_id,
                p.id AS snapshot_id,
                p.product_slug,
                p.product_title_uz,
                p.product_title_ru,
                e.result_position,
                e.occurred_at

            FROM public.analytics_events e

            JOIN enriched q
                ON q.search_id = e.search_id
                AND q.session_id = e.session_id

            LEFT JOIN public.analytics_product_snapshots p
                ON p.id = e.product_snapshot_id
                AND p.session_id = e.session_id
                AND p.product_id = e.product_id

            WHERE e.search_id = ?
              AND e.event_type = 'SEARCH_RESULT_CLICKED'
              AND e.occurred_at < ?

            ORDER BY e.occurred_at DESC,
                     e.event_id DESC

            LIMIT ?
            OFFSET ?
            """);

        query.args().add(searchId);
        query.args().add(utc(request.to()));

        paginate(query, request);

        return jdbc.query(
            query.sql().toString(),
            (rs, row) ->
                new AnalyticsSearchProductClickResponse(
                    uuid(rs, "event_id"),
                    uuid(rs, "search_id"),
                    uuid(rs, "product_id"),
                    uuid(rs, "snapshot_id"),
                    rs.getString("product_slug"),
                    rs.getString("product_title_uz"),
                    rs.getString("product_title_ru"),
                    rs.getObject(
                        "result_position", Integer.class),
                    instant(rs, "occurred_at")
                ),
            query.args().toArray()
        );
    }

    private void paginate(
            Query query,
            AnalyticsSearchReportRequest request) {

        query.args().add(request.size() + 1);

        query.args().add(
            (long) request.page() * request.size());
    }

    private UUID uuid(
            ResultSet rs,
            String column) throws SQLException {

        return rs.getObject(column, UUID.class);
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

    private OffsetDateTime utc(Instant value) {

        return OffsetDateTime.ofInstant(
            value, ZoneOffset.UTC);
    }
}
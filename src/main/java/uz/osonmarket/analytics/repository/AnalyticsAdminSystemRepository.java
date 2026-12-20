package uz.osonmarket.analytics.repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsSystemReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsSystemStatisticsResponse;

@Repository
public class AnalyticsAdminSystemRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminSystemRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String METRICS = """
        COUNT(DISTINCT subject_id) AS unique_subjects,

        COUNT(DISTINCT session_id) AS unique_sessions,

        COUNT(*) FILTER (
            WHERE event_type = 'API_ERROR'
        ) AS api_errors,

        COUNT(*) FILTER (
            WHERE event_type = 'UI_ERROR'
        ) AS ui_errors,

        COUNT(*) FILTER (
            WHERE load_ms IS NOT NULL
        ) AS page_load_samples,

        ROUND(AVG(load_ms), 2) AS average_load_ms,

        MIN(load_ms) AS minimum_load_ms,

        MAX(load_ms) AS maximum_load_ms,

        ROUND((
            percentile_cont(0.50)
            WITHIN GROUP (ORDER BY load_ms)
        )::numeric, 2) AS p50_load_ms,

        ROUND((
            percentile_cont(0.95)
            WITHIN GROUP (ORDER BY load_ms)
        )::numeric, 2) AS p95_load_ms,

        ROUND((
            percentile_cont(0.99)
            WITHIN GROUP (ORDER BY load_ms)
        )::numeric, 2) AS p99_load_ms
        """;

    private static final RowMapper<AnalyticsSystemStatisticsResponse>
            MAPPER = (rs, row) ->
        new AnalyticsSystemStatisticsResponse(
            rs.getString("day"),
            rs.getString("channel"),
            rs.getLong("unique_subjects"),
            rs.getLong("unique_sessions"),
            rs.getLong("api_errors"),
            rs.getLong("ui_errors"),
            rs.getLong("page_load_samples"),
            rs.getBigDecimal("average_load_ms"),
            rs.getObject("minimum_load_ms", Long.class),
            rs.getObject("maximum_load_ms", Long.class),
            rs.getBigDecimal("p50_load_ms"),
            rs.getBigDecimal("p95_load_ms"),
            rs.getBigDecimal("p99_load_ms")
        );

    private record Query(
            String sql,
            List<Object> args
    ) {
    }

    private Query filtered(
            AnalyticsSystemReportRequest request) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH filtered AS (
                SELECT
                    e.subject_id,
                    e.session_id,
                    e.event_type,
                    e.occurred_at,
                    s.channel,

                    CASE
                        WHEN e.event_type = 'PAGE_LOAD_DURATION'
                         AND e.duration_ms > 0
                         AND e.duration_ms <= 86400000
                        THEN CAST(e.duration_ms AS bigint)
                        ELSE NULL
                    END AS load_ms

                FROM analytics_events e

                JOIN analytics_sessions s
                  ON s.id = e.session_id
                 AND s.subject_id = e.subject_id

                WHERE e.occurred_at >= ?
                  AND e.occurred_at < ?

                  AND e.event_type IN (
                      'API_ERROR',
                      'UI_ERROR',
                      'PAGE_LOAD_DURATION'
                  )
            """);

        args.add(OffsetDateTime.ofInstant(
            request.from(), ZoneOffset.UTC));

        args.add(OffsetDateTime.ofInstant(
            request.to(), ZoneOffset.UTC));

        if (request.channel() != null) {
            sql.append(" AND s.channel = ? ");
            args.add(request.channel());
        }

        sql.append(") ");

        return new Query(sql.toString(), args);
    }

    public AnalyticsSystemStatisticsResponse summary(
            AnalyticsSystemReportRequest request) {

        Query query = filtered(request);

        return jdbc.queryForObject(
            query.sql() +
            " SELECT NULL::text AS day, " +
            " NULL::text AS channel, " +
            METRICS +
            " FROM filtered ",
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsSystemStatisticsResponse> channels(
            AnalyticsSystemReportRequest request) {

        Query query = filtered(request);

        return jdbc.query(
            query.sql() +
            """
            SELECT
                NULL::text AS day,
                channel,
            """ +
            METRICS +
            """
            FROM filtered
            GROUP BY channel
            ORDER BY channel
            """,
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsSystemStatisticsResponse> daily(
            AnalyticsSystemReportRequest request) {

        Query query = filtered(request);
        var args = new ArrayList<>(query.args());

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            query.sql() +
            """
            SELECT
                CAST(
                    occurred_at AT TIME ZONE 'Asia/Tashkent'
                    AS date
                )::text AS day,
                NULL::text AS channel,
            """ +
            METRICS +
            """
            FROM filtered
            GROUP BY 1
            ORDER BY 1 DESC
            LIMIT ? OFFSET ?
            """,
            MAPPER,
            args.toArray()
        );
    }

    public boolean serverEventsAvailable() {
        // This report intentionally uses client events only.
        return false;
    }
}
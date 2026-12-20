package uz.osonmarket.analytics.repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsAuthReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAuthStatisticsResponse;

@Repository
public class AnalyticsAdminAuthRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminAuthRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String METRICS = """
        COUNT(DISTINCT subject_id) AS unique_subjects,
        COUNT(DISTINCT session_id) AS unique_sessions,
        COUNT(*) FILTER (
            WHERE event_type = 'LOGIN_SUCCEEDED'
        ) AS login_succeeded,
        COUNT(*) FILTER (
            WHERE event_type = 'LOGOUT'
        ) AS logout_events
        """;

    private static final RowMapper<AnalyticsAuthStatisticsResponse>
            MAPPER = (rs, row) ->
        new AnalyticsAuthStatisticsResponse(
            rs.getString("day"),
            rs.getString("channel"),
            rs.getLong("unique_subjects"),
            rs.getLong("unique_sessions"),
            rs.getLong("login_succeeded"),
            rs.getLong("logout_events")
        );

    private record Query(
            String sql,
            List<Object> args
    ) {
    }

    private Query filtered(
            AnalyticsAuthReportRequest request) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder(
            "WITH source AS (" +
            AnalyticsAdminEventSource.sql(jdbc) +
            """
            ), filtered AS (
                SELECT *
                FROM source
                WHERE occurred_at >= ?
                  AND occurred_at < ?
                  AND event_type IN (
                      'LOGIN_SUCCEEDED',
                      'LOGOUT'
                  )
            """
        );

        args.add(OffsetDateTime.ofInstant(
            request.from(), ZoneOffset.UTC));

        args.add(OffsetDateTime.ofInstant(
            request.to(), ZoneOffset.UTC));

        if (request.channel() != null) {
            sql.append(" AND channel = ? ");
            args.add(request.channel());
        }

        sql.append(") ");

        return new Query(sql.toString(), args);
    }

    public AnalyticsAuthStatisticsResponse summary(
            AnalyticsAuthReportRequest request) {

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

    public List<AnalyticsAuthStatisticsResponse> channels(
            AnalyticsAuthReportRequest request) {

        Query query = filtered(request);

        return jdbc.query(
            query.sql() +
            """
            SELECT
                NULL::text AS day,
                COALESCE(channel, 'SERVER') AS channel,
            """ +
            METRICS +
            """
            FROM filtered
            GROUP BY COALESCE(channel, 'SERVER')
            ORDER BY channel
            """,
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsAuthStatisticsResponse> daily(
            AnalyticsAuthReportRequest request) {

        Query query = filtered(request);
        var args = new ArrayList<>(query.args());

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            query.sql() +
            """
            SELECT
                CAST(
                    (occurred_at AT TIME ZONE 'Asia/Tashkent')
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
        return Boolean.TRUE.equals(
            jdbc.queryForObject(
                """
                SELECT to_regclass(
                    'public.analytics_server_events'
                ) IS NOT NULL
                """,
                Boolean.class
            )
        );
    }
}
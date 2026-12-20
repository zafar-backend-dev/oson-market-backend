package uz.osonmarket.analytics.repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsProfileReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsProfileStatisticsResponse;

@Repository
public class AnalyticsAdminProfileRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminProfileRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String METRICS = """
        COUNT(DISTINCT subject_id) AS unique_subjects,
        COUNT(DISTINCT session_id) AS unique_sessions,
        COUNT(*) FILTER (
            WHERE event_type = 'PROFILE_OPENED'
        ) AS profile_opened,
        COUNT(*) FILTER (
            WHERE event_type = 'PROFILE_UPDATED'
        ) AS profile_updated,
        COUNT(*) FILTER (
            WHERE event_type = 'AVATAR_CHANGED'
        ) AS avatar_changed,
        COUNT(*) FILTER (
            WHERE event_type = 'LANGUAGE_CHANGED'
        ) AS language_changed,
        COUNT(*) FILTER (
            WHERE event_type = 'SETTINGS_OPENED'
        ) AS settings_opened
        """;

    private static final RowMapper<AnalyticsProfileStatisticsResponse>
            MAPPER = (rs, row) ->
        new AnalyticsProfileStatisticsResponse(
            rs.getString("day"),
            rs.getString("channel"),
            rs.getLong("unique_subjects"),
            rs.getLong("unique_sessions"),
            rs.getLong("profile_opened"),
            rs.getLong("profile_updated"),
            rs.getLong("avatar_changed"),
            rs.getLong("language_changed"),
            rs.getLong("settings_opened")
        );

    private record Query(
            String sql,
            List<Object> args
    ) {
    }

    private Query filtered(
            AnalyticsProfileReportRequest request) {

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
                      'PROFILE_OPENED',
                      'PROFILE_UPDATED',
                      'AVATAR_CHANGED',
                      'LANGUAGE_CHANGED',
                      'SETTINGS_OPENED'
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

    public AnalyticsProfileStatisticsResponse summary(
            AnalyticsProfileReportRequest request) {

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

    public List<AnalyticsProfileStatisticsResponse> channels(
            AnalyticsProfileReportRequest request) {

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

    public List<AnalyticsProfileStatisticsResponse> daily(
            AnalyticsProfileReportRequest request) {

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
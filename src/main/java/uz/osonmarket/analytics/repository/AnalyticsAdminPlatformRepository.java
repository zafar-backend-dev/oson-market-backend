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

import uz.osonmarket.analytics.dto.request.AnalyticsPlatformReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsPlatformStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSessionStatisticsResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsScreenStatisticsResponse;

@Repository
public class AnalyticsAdminPlatformRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminPlatformRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private record Query(
            StringBuilder sql,
            List<Object> args) {
    }

    private Query filtered(AnalyticsPlatformReportRequest request) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH selected_sessions AS (
                SELECT s.*
                FROM public.analytics_sessions s
                WHERE s.started_at < ?
                  AND COALESCE(
                      s.ended_at,
                      s.last_activity_at
                  ) >= ?
            """);

        args.add(utc(request.to()));
        args.add(utc(request.from()));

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

            filtered_events AS (
                SELECT e.*, s.subject_id, s.channel

                FROM public.analytics_events e

                JOIN selected_sessions s
                    ON s.id = e.session_id

                WHERE e.occurred_at >= ?
                  AND e.occurred_at < ?
            )
            """);

        args.add(utc(request.from()));
        args.add(utc(request.to()));

        return new Query(sql, args);
    }

    public List<AnalyticsPlatformStatisticsResponse> platforms(
            AnalyticsPlatformReportRequest request) {

        var query = filtered(request);

        query.sql().append("""
            , session_stats AS (
                SELECT
                    channel,
                    COUNT(*) AS sessions,
                    COUNT(DISTINCT subject_id) AS unique_subjects,
                    COUNT(*) FILTER (
                        WHERE ended_at IS NOT NULL
                    ) AS ended_sessions,
                    COUNT(*) FILTER (
                        WHERE ended_at IS NULL
                    ) AS unclosed_sessions

                FROM selected_sessions
                GROUP BY channel
            ),

            event_stats AS (
                SELECT
                    channel,
                    COUNT(*) AS total_events,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PAGE_ENTERED'
                    ) AS page_entries,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PAGE_EXITED'
                    ) AS page_exits,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PAGE_REFRESHED'
                    ) AS page_refreshes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PULL_TO_REFRESH'
                    ) AS pull_refreshes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'NAVIGATION_BACK'
                    ) AS back_navigations,

                    COUNT(*) FILTER (
                        WHERE event_type = 'NAVIGATION_FORWARD'
                    ) AS forward_navigations,

                    COUNT(*) FILTER (
                        WHERE event_type = 'APP_OPENED'
                    ) AS app_opens,

                    COUNT(*) FILTER (
                        WHERE event_type = 'APP_BACKGROUNDED'
                    ) AS app_backgrounds,

                    COUNT(*) FILTER (
                        WHERE event_type = 'APP_RESUMED'
                    ) AS app_resumes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'NETWORK_OFFLINE'
                    ) AS network_disconnects,

                    COUNT(*) FILTER (
                        WHERE event_type = 'NETWORK_ONLINE'
                    ) AS network_reconnects,

                    COUNT(*) FILTER (
                        WHERE event_type = 'UI_ERROR'
                    ) AS ui_errors,

                    COUNT(*) FILTER (
                        WHERE event_type = 'API_ERROR'
                    ) AS api_errors

                FROM filtered_events
                GROUP BY channel
            )

            SELECT s.*, e.total_events,
                e.page_entries,
                e.page_exits,
                e.page_refreshes,
                e.pull_refreshes,
                e.back_navigations,
                e.forward_navigations,
                e.app_opens,
                e.app_backgrounds,
                e.app_resumes,
                e.network_disconnects,
                e.network_reconnects,
                e.ui_errors,
                e.api_errors

            FROM session_stats s

            LEFT JOIN event_stats e
                ON e.channel = s.channel

            ORDER BY s.channel
            """);

        return jdbc.query(
            query.sql().toString(),
            (rs, row) -> new AnalyticsPlatformStatisticsResponse(
                rs.getString("channel"),
                rs.getLong("sessions"),
                rs.getLong("unique_subjects"),
                rs.getLong("ended_sessions"),
                rs.getLong("unclosed_sessions"),
                rs.getLong("total_events"),
                rs.getLong("page_entries"),
                rs.getLong("page_exits"),
                rs.getLong("page_refreshes"),
                rs.getLong("pull_refreshes"),
                rs.getLong("back_navigations"),
                rs.getLong("forward_navigations"),
                rs.getLong("app_opens"),
                rs.getLong("app_backgrounds"),
                rs.getLong("app_resumes"),
                rs.getLong("network_disconnects"),
                rs.getLong("network_reconnects"),
                rs.getLong("ui_errors"),
                rs.getLong("api_errors")
            ),
            query.args().toArray()
        );
    }

    public List<AnalyticsSessionStatisticsResponse> sessions(
            AnalyticsPlatformReportRequest request) {

        var query = filtered(request);

        query.sql().append("""
            , selected AS (
                SELECT *
                FROM selected_sessions

                ORDER BY started_at DESC, id DESC

                LIMIT ?
                OFFSET ?
            )

            SELECT
                s.id,
                s.subject_id,
                s.channel,
                s.language,
                s.started_at,
                s.last_activity_at,
                s.ended_at,
                s.active_duration_ms,

                GREATEST(
                    0,
                    EXTRACT(EPOCH FROM (
                        COALESCE(s.ended_at, s.last_activity_at)
                        - s.started_at
                    )) * 1000
                )::BIGINT AS observed_duration_ms,

                a.event_count,
                a.distinct_screens,
                a.page_refreshes,
                a.pull_refreshes,
                a.product_opens,
                a.search_submissions,
                a.network_disconnects,
                a.network_reconnects,
                latest.screen_code AS last_screen

            FROM selected s

            LEFT JOIN LATERAL (
                SELECT
                    COUNT(*) AS event_count,

                    COUNT(DISTINCT screen_code)
                        AS distinct_screens,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PAGE_REFRESHED'
                    ) AS page_refreshes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PULL_TO_REFRESH'
                    ) AS pull_refreshes,

                    COUNT(*) FILTER (
                        WHERE event_type = 'PRODUCT_OPENED'
                    ) AS product_opens,

                    COUNT(*) FILTER (
                        WHERE event_type = 'SEARCH_SUBMITTED'
                    ) AS search_submissions,

                    COUNT(*) FILTER (
                        WHERE event_type = 'NETWORK_OFFLINE'
                    ) AS network_disconnects,

                    COUNT(*) FILTER (
                        WHERE event_type = 'NETWORK_ONLINE'
                    ) AS network_reconnects

                FROM filtered_events e
                WHERE e.session_id = s.id
            ) a ON TRUE

            LEFT JOIN LATERAL (
                SELECT e.screen_code
                FROM filtered_events e

                WHERE e.session_id = s.id
                  AND e.screen_code IS NOT NULL

                ORDER BY e.occurred_at DESC,
                         e.sequence_no DESC

                LIMIT 1
            ) latest ON TRUE

            ORDER BY s.started_at DESC, s.id DESC
            """);

        paginate(query, request);

        return jdbc.query(
            query.sql().toString(),
            (rs, row) -> new AnalyticsSessionStatisticsResponse(
                rs.getObject("id", UUID.class),
                rs.getObject("subject_id", UUID.class),
                rs.getString("channel"),
                rs.getString("language"),
                instant(rs, "started_at"),
                instant(rs, "last_activity_at"),
                instant(rs, "ended_at"),
                rs.getLong("observed_duration_ms"),
                rs.getLong("active_duration_ms"),
                rs.getLong("event_count"),
                rs.getLong("distinct_screens"),
                rs.getLong("page_refreshes"),
                rs.getLong("pull_refreshes"),
                rs.getLong("product_opens"),
                rs.getLong("search_submissions"),
                rs.getLong("network_disconnects"),
                rs.getLong("network_reconnects"),
                rs.getString("last_screen")
            ),
            query.args().toArray()
        );
    }

    public List<AnalyticsScreenStatisticsResponse> screens(
            AnalyticsPlatformReportRequest request) {

        var query = filtered(request);

        query.sql().append("""
            SELECT
                screen_code,
                COUNT(*) AS total_events,

                COUNT(DISTINCT subject_id)
                    AS unique_subjects,

                COUNT(DISTINCT session_id)
                    AS unique_sessions,

                COUNT(*) FILTER (
                    WHERE event_type = 'PAGE_ENTERED'
                ) AS page_entries,

                COUNT(*) FILTER (
                    WHERE event_type = 'PAGE_EXITED'
                ) AS page_exits,

                COUNT(*) FILTER (
                    WHERE event_type IN (
                        'PAGE_REFRESHED',
                        'PULL_TO_REFRESH'
                    )
                ) AS refreshes,

                COUNT(*) FILTER (
                    WHERE event_type = 'BUTTON_CLICKED'
                ) AS button_clicks,

                COALESCE(SUM(duration_ms) FILTER (
                    WHERE event_type = 'ELEMENT_VIEW_DURATION'
                ), 0) AS element_duration_ms,

                COUNT(*) FILTER (
                    WHERE event_type = 'UI_ERROR'
                ) AS ui_errors,

                COUNT(*) FILTER (
                    WHERE event_type = 'API_ERROR'
                ) AS api_errors

            FROM filtered_events

            WHERE screen_code IS NOT NULL

            GROUP BY screen_code

            ORDER BY total_events DESC, screen_code

            LIMIT ?
            OFFSET ?
            """);

        paginate(query, request);

        return jdbc.query(
            query.sql().toString(),
            (rs, row) -> new AnalyticsScreenStatisticsResponse(
                rs.getString("screen_code"),
                rs.getLong("total_events"),
                rs.getLong("unique_subjects"),
                rs.getLong("unique_sessions"),
                rs.getLong("page_entries"),
                rs.getLong("page_exits"),
                rs.getLong("refreshes"),
                rs.getLong("button_clicks"),
                rs.getLong("element_duration_ms"),
                rs.getLong("ui_errors"),
                rs.getLong("api_errors")
            ),
            query.args().toArray()
        );
    }

    private void paginate(
            Query query,
            AnalyticsPlatformReportRequest request) {

        query.args().add(request.size() + 1);
        query.args().add(
            (long) request.page() * request.size());
    }

    private OffsetDateTime utc(Instant value) {
        return OffsetDateTime.ofInstant(value, ZoneOffset.UTC);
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
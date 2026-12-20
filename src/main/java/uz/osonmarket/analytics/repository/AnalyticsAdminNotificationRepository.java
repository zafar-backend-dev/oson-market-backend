package uz.osonmarket.analytics.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsNotificationReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsNotificationReportPage;

@Repository
public class AnalyticsAdminNotificationRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminNotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public AnalyticsNotificationReportPage.Summary summary(
            AnalyticsNotificationReportRequest request) {

        return jdbc.queryForObject("""
            SELECT
                COUNT(*) FILTER (
                    WHERE e.event_type = 'NOTIFICATION_OPENED'
                ) AS opened,
                COUNT(*) FILTER (
                    WHERE e.event_type = 'NOTIFICATION_CLICKED'
                ) AS clicked,
                COUNT(DISTINCT s.subject_id) AS subjects,
                COUNT(DISTINCT s.id) AS sessions
            FROM public.analytics_events e
            JOIN public.analytics_sessions s
                ON s.id = e.session_id
            WHERE e.event_type IN (
                'NOTIFICATION_OPENED',
                'NOTIFICATION_CLICKED'
            )
              AND e.occurred_at >= ?
              AND e.occurred_at < ?
              AND (? IS NULL OR s.channel = ?)
            """,
            (rs, row) -> {
                long opened = rs.getLong("opened");
                long clicked = rs.getLong("clicked");

                return new AnalyticsNotificationReportPage.Summary(
                    opened,
                    clicked,
                    rs.getLong("subjects"),
                    rs.getLong("sessions"),
                    opened == 0 ? 0.0 :
                        Math.round(clicked * 10000.0 / opened) / 100.0
                );
            },
            Timestamp.from(request.from()),
            Timestamp.from(request.to()),
            request.channel(),
            request.channel()
        );
    }

    public List<AnalyticsNotificationReportPage.ChannelStatistics>
    channels(AnalyticsNotificationReportRequest request) {

        return jdbc.query("""
            SELECT
                s.channel,
                COUNT(*) FILTER (
                    WHERE e.event_type = 'NOTIFICATION_OPENED'
                ) AS opened,
                COUNT(*) FILTER (
                    WHERE e.event_type = 'NOTIFICATION_CLICKED'
                ) AS clicked,
                COUNT(DISTINCT s.subject_id) AS subjects
            FROM public.analytics_events e
            JOIN public.analytics_sessions s
                ON s.id = e.session_id
            WHERE e.event_type IN (
                'NOTIFICATION_OPENED',
                'NOTIFICATION_CLICKED'
            )
              AND e.occurred_at >= ?
              AND e.occurred_at < ?
              AND (? IS NULL OR s.channel = ?)
            GROUP BY s.channel
            ORDER BY s.channel
            """,
            (rs, row) ->
                new AnalyticsNotificationReportPage.ChannelStatistics(
                    rs.getString("channel"),
                    rs.getLong("opened"),
                    rs.getLong("clicked"),
                    rs.getLong("subjects")
                ),
            Timestamp.from(request.from()),
            Timestamp.from(request.to()),
            request.channel(),
            request.channel()
        );
    }

    public List<AnalyticsNotificationReportPage.DailyStatistics>
    daily(AnalyticsNotificationReportRequest request) {

        return jdbc.query("""
            SELECT
                date_trunc(
                    'day',
                    e.occurred_at AT TIME ZONE 'Asia/Tashkent'
                ) AT TIME ZONE 'Asia/Tashkent' AS report_date,
                COUNT(*) FILTER (
                    WHERE e.event_type = 'NOTIFICATION_OPENED'
                ) AS opened,
                COUNT(*) FILTER (
                    WHERE e.event_type = 'NOTIFICATION_CLICKED'
                ) AS clicked,
                COUNT(DISTINCT s.subject_id) AS subjects
            FROM public.analytics_events e
            JOIN public.analytics_sessions s
                ON s.id = e.session_id
            WHERE e.event_type IN (
                'NOTIFICATION_OPENED',
                'NOTIFICATION_CLICKED'
            )
              AND e.occurred_at >= ?
              AND e.occurred_at < ?
              AND (? IS NULL OR s.channel = ?)
            GROUP BY report_date
            ORDER BY report_date DESC
            LIMIT ?
            OFFSET ?
            """,
            (rs, row) ->
                new AnalyticsNotificationReportPage.DailyStatistics(
                    rs.getTimestamp("report_date").toInstant(),
                    rs.getLong("opened"),
                    rs.getLong("clicked"),
                    rs.getLong("subjects")
                ),
            Timestamp.from(request.from()),
            Timestamp.from(request.to()),
            request.channel(),
            request.channel(),
            request.size() + 1,
            (long) request.page() * request.size()
        );
    }
}
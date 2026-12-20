package uz.osonmarket.analytics.repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsChatReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsChatStatisticsResponse;

@Repository
public class AnalyticsAdminChatRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminChatRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String METRICS = """
        COUNT(DISTINCT subject_id) AS unique_subjects,
        COUNT(DISTINCT session_id) AS unique_sessions,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_OPENED'
        ) AS chat_opened,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_CLOSED'
        ) AS chat_closed,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_TYPING_STARTED'
        ) AS typing_started,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_TYPING_STOPPED'
        ) AS typing_stopped,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_DRAFT_CLEARED'
        ) AS draft_cleared,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_DRAFT_ABANDONED'
        ) AS draft_abandoned,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_MESSAGE_SENT'
        ) AS messages_sent,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_MESSAGE_DELETED'
        ) AS messages_deleted,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_VOICE_SENT'
        ) AS voice_sent,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_ATTACHMENT_SENT'
        ) AS attachments_sent,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_REACTION_ADDED'
        ) AS reactions_added,

        COUNT(*) FILTER (
            WHERE event_type = 'BUTTON_CLICKED'
              AND screen_code = 'PRODUCT_DETAIL'
              AND element_code = 'PRODUCT_SUPPORT'
        ) AS product_support_clicks,

        COUNT(*) FILTER (
            WHERE event_type = 'CHAT_MESSAGE_SENT'
              AND product_id IS NOT NULL
        ) AS product_support_messages
        """;

    private static final RowMapper<AnalyticsChatStatisticsResponse>
            MAPPER = (rs, row) ->
        new AnalyticsChatStatisticsResponse(
            rs.getObject("product_id", UUID.class),
            rs.getLong("unique_subjects"),
            rs.getLong("unique_sessions"),
            rs.getLong("chat_opened"),
            rs.getLong("chat_closed"),
            rs.getLong("typing_started"),
            rs.getLong("typing_stopped"),
            rs.getLong("draft_cleared"),
            rs.getLong("draft_abandoned"),
            rs.getLong("messages_sent"),
            rs.getLong("messages_deleted"),
            rs.getLong("voice_sent"),
            rs.getLong("attachments_sent"),
            rs.getLong("reactions_added"),
            rs.getLong("product_support_clicks"),
            rs.getLong("product_support_messages")
        );

    private record Query(
        String sql,
        List<Object> args
    ) {
    }

    private Query filtered(
            AnalyticsChatReportRequest request) {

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
                  AND (
                      event_type IN (
                          'CHAT_OPENED',
                          'CHAT_CLOSED',
                          'CHAT_TYPING_STARTED',
                          'CHAT_TYPING_STOPPED',
                          'CHAT_DRAFT_CLEARED',
                          'CHAT_DRAFT_ABANDONED',
                          'CHAT_MESSAGE_SENT',
                          'CHAT_MESSAGE_DELETED',
                          'CHAT_VOICE_SENT',
                          'CHAT_ATTACHMENT_SENT',
                          'CHAT_REACTION_ADDED'
                      )
                      OR (
                          event_type = 'BUTTON_CLICKED'
                          AND screen_code = 'PRODUCT_DETAIL'
                          AND element_code = 'PRODUCT_SUPPORT'
                      )
                  )
            """);

        args.add(OffsetDateTime.ofInstant(
            request.from(), ZoneOffset.UTC));

        args.add(OffsetDateTime.ofInstant(
            request.to(), ZoneOffset.UTC));

        if (request.subjectId() != null) {
            sql.append(" AND subject_id = ? ");
            args.add(request.subjectId());
        }

        if (request.productId() != null) {
            sql.append(" AND product_id = ? ");
            args.add(request.productId());
        }

        if (request.channel() != null) {
            sql.append(" AND channel = ? ");
            args.add(request.channel());
        }

        sql.append(") ");

        return new Query(sql.toString(), args);
    }

    public AnalyticsChatStatisticsResponse summary(
            AnalyticsChatReportRequest request) {

        Query query = filtered(request);

        return jdbc.queryForObject(
            query.sql() +
            " SELECT NULL::uuid AS product_id, " +
            METRICS +
            " FROM filtered ",
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsChatStatisticsResponse> products(
            AnalyticsChatReportRequest request) {

        Query query = filtered(request);

        var args = new ArrayList<>(query.args());

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            query.sql() +
            " SELECT product_id, " +
            METRICS +
            """
            FROM filtered
            WHERE product_id IS NOT NULL
            GROUP BY product_id
            ORDER BY product_support_messages DESC,
                     product_support_clicks DESC,
                     product_id
            LIMIT ?
            OFFSET ?
            """,
            MAPPER,
            args.toArray()
        );
    }

    public boolean serverEventsAvailable() {
        return Boolean.TRUE.equals(
            jdbc.queryForObject(
                "SELECT to_regclass('public.analytics_server_events') IS NOT NULL",
                Boolean.class
            )
        );
    }

    public boolean serverProductAttributionAvailable() {
        return Boolean.TRUE.equals(
            jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                      AND table_name = 'analytics_server_events'
                      AND column_name = 'product_id'
                )
                """, Boolean.class)
        );
    }
}
package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.List;
import java.util.Optional;
import java.util.LinkedHashMap;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.response.AnalyticsSubjectSummaryResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsSubjectProfileResponse;

@Repository
public class AnalyticsAdminSubjectRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminSubjectRepository(
            JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }


    private String subjectEventSource() {

        String client = """
            SELECT
                e.event_type,
                a.subject_id,
                e.occurred_at,
                e.product_id,
                e.image_id,
                e.category_id
            FROM public.analytics_events e
            JOIN public.analytics_sessions a
                ON a.id = e.session_id
            WHERE e.event_type NOT IN (
                'ORDER_CREATED',
                'ORDER_CANCELLED',
                'ORDER_COMPLETED',
                'PAYMENT_SUCCEEDED',
                'PAYMENT_FAILED',
                'PAYMENT_CANCELLED'
            )
            """;

        boolean exists = Boolean.TRUE.equals(
            jdbc.queryForObject(
                "SELECT to_regclass('public.analytics_server_events') IS NOT NULL",
                Boolean.class));

        if (!exists) {
            return client;
        }

        return client + """
            UNION ALL

            SELECT
                event_type,
                subject_id,
                occurred_at,
                NULL::uuid AS product_id,
                NULL::uuid AS image_id,
                NULL::uuid AS category_id
            FROM public.analytics_server_events
            """;
    }

    public boolean exists(UUID subjectId) {

        return Boolean.TRUE.equals(
            jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM public.analytics_subjects
                    WHERE id = ?
                      AND user_id IS NOT NULL
                )
                """,
                Boolean.class,
                subjectId
            )
        );
    }

    public Optional<UUID> findSubjectId(UUID userId) {

        var rows = jdbc.query("""
            SELECT id
            FROM public.analytics_subjects
            WHERE user_id = ?
            """,
            (rs, row) -> rs.getObject(
                "id", UUID.class),
            userId
        );

        return rows.stream().findFirst();
    }

    public List<AnalyticsSubjectSummaryResponse> findSubjects(
            int page,
            int size) {

        return jdbc.query("""
            WITH selected AS (
                SELECT id, user_id, created_at
                FROM public.analytics_subjects
                WHERE user_id IS NOT NULL
                ORDER BY created_at DESC, id
                LIMIT ?
                OFFSET ?
            )

            SELECT
                s.id,
                s.user_id,
                s.created_at,

                COALESCE(
                    c.analytics_allowed
                    AND c.policy_version = 1,
                    FALSE
                ) AS analytics_allowed,

                COALESCE(
                    c.analytics_allowed
                    AND c.personalization_allowed
                    AND c.policy_version = 1,
                    FALSE
                ) AS personalization_allowed,

                activity.last_activity_at,
                activity.total_sessions,
                events.total_events

            FROM selected s

            LEFT JOIN public.analytics_consents c
                ON c.subject_id = s.id

            LEFT JOIN LATERAL (
                SELECT
                    MAX(a.last_activity_at)
                        AS last_activity_at,

                    COUNT(*) AS total_sessions

                FROM public.analytics_sessions a
                WHERE a.subject_id = s.id
            ) activity ON TRUE

            LEFT JOIN LATERAL (
                SELECT COUNT(*) AS total_events
                FROM (
                    %s
                ) e
                WHERE e.subject_id = s.id
            ) events ON TRUE

            ORDER BY s.created_at DESC, s.id
            """.formatted(subjectEventSource()),
            (rs, row) ->
                new AnalyticsSubjectSummaryResponse(
                    rs.getObject("id", UUID.class),
                    rs.getObject("user_id", UUID.class),
                    instant(rs.getObject(
                        "created_at",
                        OffsetDateTime.class)),
                    rs.getBoolean("analytics_allowed"),
                    rs.getBoolean("personalization_allowed"),
                    instant(rs.getObject(
                        "last_activity_at",
                        OffsetDateTime.class)),
                    rs.getLong("total_sessions"),
                    rs.getLong("total_events")
                ),
            size + 1,
            (long) page * size
        );
    }

    public Optional<AnalyticsSubjectProfileResponse> profile(
            UUID subjectId,
            Instant from,
            Instant to) {

        var eventCounts = new LinkedHashMap<String, Long>();

        jdbc.query("""
            SELECT
                t.code,
                COALESCE(c.event_count, 0) AS event_count

            FROM public.analytics_event_types t

            LEFT JOIN (
                SELECT e.event_type, COUNT(*) AS event_count

                FROM (
                    %s
                ) e
                WHERE e.subject_id = ?
                  AND e.occurred_at >= ?
                  AND e.occurred_at < ?
                GROUP BY e.event_type
            ) c ON c.event_type = t.code

            ORDER BY t.category, t.code
            """.formatted(subjectEventSource()),
            rs -> {
                eventCounts.put(
                    rs.getString("code"),
                    rs.getLong("event_count")
                );
            },
            subjectId,
            utc(from),
            utc(to)
        );

        var rows = jdbc.query("""
            WITH session_stats AS (
                SELECT
                    COUNT(*) AS total_sessions,

                    COUNT(*) FILTER (
                        WHERE channel = 'WEB'
                    ) AS web_sessions,

                    COUNT(*) FILTER (
                        WHERE channel = 'APP'
                    ) AS android_sessions,

                    COUNT(*) FILTER (
                        WHERE channel = 'IOS'
                    ) AS ios_sessions

                FROM public.analytics_sessions

                WHERE subject_id = ?
                  AND started_at >= ?
                  AND started_at < ?
            ),

            lifetime AS (
                SELECT
                    MIN(started_at) AS first_session_at,

                    MAX(last_activity_at)
                        AS last_activity_at

                FROM public.analytics_sessions
                WHERE subject_id = ?
            ),

            event_stats AS (
                SELECT
                    COUNT(*) AS total_events,

                    COUNT(DISTINCT e.product_id)
                        AS unique_products,

                    COUNT(DISTINCT e.image_id)
                        AS unique_images,

                    COUNT(DISTINCT e.category_id)
                        AS unique_categories,

                    COALESCE(SUM(e.duration_ms) FILTER (
                        WHERE e.event_type =
                            'PRODUCT_VIEW_DURATION'
                    ), 0) AS product_duration,

                    COALESCE(SUM(e.duration_ms) FILTER (
                        WHERE e.event_type =
                            'PRODUCT_IMAGE_VIEW_DURATION'
                    ), 0) AS image_duration

                FROM public.analytics_events e

                JOIN public.analytics_sessions a
                    ON a.id = e.session_id

                WHERE a.subject_id = ?
                  AND e.occurred_at >= ?
                  AND e.occurred_at < ?
            ),

            search_stats AS (
                SELECT
                    COUNT(*) AS search_count,

                    COUNT(*) FILTER (
                        WHERE q.result_count = 0
                    ) AS empty_search_count

                FROM public.analytics_searches q

                JOIN public.analytics_sessions a
                    ON a.id = q.session_id

                WHERE a.subject_id = ?
                  AND q.submitted_at >= ?
                  AND q.submitted_at < ?
            )

            SELECT
                s.id,
                s.user_id,
                s.created_at,

                COALESCE(
                    c.analytics_allowed
                    AND c.policy_version = 1,
                    FALSE
                ) AS analytics_allowed,

                COALESCE(
                    c.analytics_allowed
                    AND c.personalization_allowed
                    AND c.policy_version = 1,
                    FALSE
                ) AS personalization_allowed,

                lifetime.*,
                session_stats.*,
                event_stats.*,
                search_stats.*

            FROM public.analytics_subjects s

            LEFT JOIN public.analytics_consents c
                ON c.subject_id = s.id

            CROSS JOIN lifetime
            CROSS JOIN session_stats
            CROSS JOIN event_stats
            CROSS JOIN search_stats

            WHERE s.id = ?
              AND s.user_id IS NOT NULL
            """,
            (rs, row) ->
                new AnalyticsSubjectProfileResponse(
                    rs.getObject("id", UUID.class),
                    rs.getObject("user_id", UUID.class),
                    instant(rs.getObject(
                        "created_at",
                        OffsetDateTime.class)),
                    rs.getBoolean("analytics_allowed"),
                    rs.getBoolean("personalization_allowed"),
                    instant(rs.getObject(
                        "first_session_at",
                        OffsetDateTime.class)),
                    instant(rs.getObject(
                        "last_activity_at",
                        OffsetDateTime.class)),
                    from,
                    to,
                    rs.getLong("total_sessions"),
                    rs.getLong("web_sessions"),
                    rs.getLong("android_sessions"),
                    rs.getLong("ios_sessions"),
                    eventCounts.values().stream().mapToLong(Long::longValue).sum(),
                    rs.getLong("unique_products"),
                    rs.getLong("unique_images"),
                    rs.getLong("unique_categories"),
                    rs.getLong("product_duration"),
                    rs.getLong("image_duration"),
                    rs.getLong("search_count"),
                    rs.getLong("empty_search_count"),
                    java.util.Collections.unmodifiableMap(
                        new LinkedHashMap<>(eventCounts))
                ),
            subjectId, utc(from), utc(to),
            subjectId,
            subjectId, utc(from), utc(to),
            subjectId, utc(from), utc(to),
            subjectId
        );

        return rows.stream().findFirst();
    }

    private Instant instant(OffsetDateTime value) {
        return value == null
            ? null
            : value.toInstant();
    }

    private OffsetDateTime utc(Instant value) {
        return OffsetDateTime.ofInstant(
            value, ZoneOffset.UTC);
    }
}
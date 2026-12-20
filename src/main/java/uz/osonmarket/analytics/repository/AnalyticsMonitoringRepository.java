package uz.osonmarket.analytics.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsMonitoringRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsMonitoringRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record UserRow(
        UUID userId,
        String username,
        UUID subjectId,
        boolean analyticsAllowed,
        OffsetDateTime lastActivityAt,
        String lastEventType,
        String channel,
        UUID productId
    ) {}

    public record UserPage(
        List<UserRow> users,
        int page,
        int size,
        boolean hasMore
    ) {}

    public UserPage findUsers(int page, int size) {

        String events = AnalyticsAdminEventSource.sql(jdbc);

        var rows = jdbc.query("""
            WITH allowed_subjects AS (
                SELECT s.id, s.user_id
                FROM public.analytics_subjects s
                JOIN public.analytics_consents c
                    ON c.subject_id = s.id
                WHERE c.analytics_allowed IS TRUE
                  AND c.policy_version = 1
            ),
            event_source AS (
                %s
            ),
            latest_events AS (
                SELECT DISTINCT ON (e.subject_id)
                    e.subject_id,
                    e.event_type,
                    e.occurred_at,
                    e.channel,
                    e.product_id
                FROM event_source e
                JOIN allowed_subjects s
                    ON s.id = e.subject_id
                ORDER BY
                    e.subject_id,
                    e.occurred_at DESC,
                    e.event_id DESC
            )
            SELECT
                u.id AS user_id,
                u.username,
                s.id AS subject_id,
                (s.id IS NOT NULL) AS analytics_allowed,
                e.occurred_at AS last_activity_at,
                e.event_type AS last_event_type,
                e.channel,
                e.product_id
            FROM public.users u
            LEFT JOIN allowed_subjects s
                ON s.user_id = u.id
            LEFT JOIN latest_events e
                ON e.subject_id = s.id
            WHERE u.role = 'USER'
            ORDER BY
                last_activity_at DESC NULLS LAST,
                u.id DESC
            LIMIT ?
            OFFSET ?
            """.formatted(events),
            (rs, row) -> new UserRow(
                rs.getObject("user_id", UUID.class),
                rs.getString("username"),
                rs.getObject("subject_id", UUID.class),
                rs.getBoolean("analytics_allowed"),
                rs.getObject(
                    "last_activity_at",
                    OffsetDateTime.class
                ),
                rs.getString("last_event_type"),
                rs.getString("channel"),
                rs.getObject("product_id", UUID.class)
            ),
            size + 1,
            (long) page * size
        );

        return new UserPage(
            List.copyOf(
                rows.subList(
                    0,
                    Math.min(rows.size(), size)
                )
            ),
            page,
            size,
            rows.size() > size
        );
    }
}
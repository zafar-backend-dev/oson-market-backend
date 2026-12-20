package uz.osonmarket.analytics.repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.response.AnalyticsOverviewResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsEventCountResponse;

@Repository
public class AnalyticsAdminOverviewRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminOverviewRepository(
            JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public AnalyticsOverviewResponse overview(
            Instant from,
            Instant to) {

        return jdbc.queryForObject("""
            WITH subject_stats AS (
                SELECT
                    COUNT(*) AS registered_subjects,

                    COUNT(*) FILTER (
                        WHERE c.analytics_allowed = TRUE
                          AND c.policy_version = 1
                    ) AS analytics_allowed,

                    COUNT(*) FILTER (
                        WHERE c.analytics_allowed = TRUE
                          AND c.personalization_allowed = TRUE
                          AND c.policy_version = 1
                    ) AS personalization_allowed

                FROM public.analytics_subjects s

                LEFT JOIN public.analytics_consents c
                    ON c.subject_id = s.id

                WHERE s.user_id IS NOT NULL
            ),

            session_stats AS (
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

                WHERE started_at >= ?
                  AND started_at < ?
            ),

            event_stats AS (
                SELECT

                    COUNT(DISTINCT e.subject_id)
                        AS active_subjects,

                    COUNT(*) AS total_events,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'PAGE_ENTERED'
                    ) AS page_views,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'PAGE_REFRESHED'
                    ) AS page_refreshes,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'PRODUCT_OPENED'
                    ) AS product_views,

                    COUNT(*) FILTER (
                        WHERE e.event_type =
                            'PRODUCT_IMAGE_VISIBLE'
                    ) AS product_image_views,

                    COALESCE(SUM(e.duration_ms) FILTER (
                        WHERE e.event_type =
                            'PRODUCT_IMAGE_VIEW_DURATION'
                    ), 0) AS product_image_duration,

                    COUNT(*) FILTER (
                        WHERE e.event_type =
                            'SEARCH_RESULT_CLICKED'
                    ) AS search_result_clicks,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'FAVORITE_ADDED'
                    ) AS favorite_adds,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'CART_ITEM_ADDED'
                    ) AS cart_adds,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'CHECKOUT_STARTED'
                    ) AS checkout_starts,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'ORDER_COMPLETED'
                    ) AS completed_orders,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'PAYMENT_SUCCEEDED'
                    ) AS successful_payments,

                    COUNT(*) FILTER (
                        WHERE e.event_type =
                            'ADVERTISEMENT_VIEWED'
                    ) AS advertisement_views,

                    COUNT(*) FILTER (
                        WHERE e.event_type =
                            'ADVERTISEMENT_CLICKED'
                    ) AS advertisement_clicks,

                    COUNT(*) FILTER (
                        WHERE e.event_type = 'CHAT_OPENED'
                    ) AS chat_opens

                FROM (%s) e

                WHERE e.occurred_at >= ?
                  AND e.occurred_at < ?
            ),

            search_stats AS (
                SELECT
                    COUNT(*) AS searches,

                    COUNT(*) FILTER (
                        WHERE result_count = 0
                    ) AS empty_searches

                FROM public.analytics_searches

                WHERE submitted_at >= ?
                  AND submitted_at < ?
            )

            SELECT *
            FROM subject_stats
            CROSS JOIN session_stats
            CROSS JOIN event_stats
            CROSS JOIN search_stats
            """.formatted(AnalyticsAdminEventSource.sql(jdbc)),
            (rs, row) -> new AnalyticsOverviewResponse(
                from,
                to,
                rs.getLong("registered_subjects"),
                rs.getLong("analytics_allowed"),
                rs.getLong("personalization_allowed"),
                rs.getLong("active_subjects"),
                rs.getLong("total_sessions"),
                rs.getLong("web_sessions"),
                rs.getLong("android_sessions"),
                rs.getLong("ios_sessions"),
                rs.getLong("total_events"),
                rs.getLong("page_views"),
                rs.getLong("page_refreshes"),
                rs.getLong("product_views"),
                rs.getLong("product_image_views"),
                rs.getLong("product_image_duration"),
                rs.getLong("searches"),
                rs.getLong("empty_searches"),
                rs.getLong("search_result_clicks"),
                rs.getLong("favorite_adds"),
                rs.getLong("cart_adds"),
                rs.getLong("checkout_starts"),
                rs.getLong("completed_orders"),
                rs.getLong("successful_payments"),
                rs.getLong("advertisement_views"),
                rs.getLong("advertisement_clicks"),
                rs.getLong("chat_opens")
            ),
            utc(from), utc(to),
            utc(from), utc(to),
            utc(from), utc(to)
        );
    }

    public List<AnalyticsEventCountResponse> eventCounts(
            Instant from,
            Instant to) {

        return jdbc.query("""
            WITH counts AS (
                SELECT
                    e.event_type,

                    COUNT(*) AS event_count,

                    COUNT(DISTINCT e.subject_id)
                        AS unique_subjects

                FROM (%s) e

                WHERE e.occurred_at >= ?
                  AND e.occurred_at < ?

                GROUP BY e.event_type
            )

            SELECT
                t.code AS event_type,
                t.category,

                COALESCE(c.event_count, 0)
                    AS event_count,

                COALESCE(c.unique_subjects, 0)
                    AS unique_subjects

            FROM public.analytics_event_types t

            LEFT JOIN counts c
                ON c.event_type = t.code

            ORDER BY
                t.category,
                event_count DESC,
                t.code
            """.formatted(AnalyticsAdminEventSource.sql(jdbc)),
            (rs, row) -> new AnalyticsEventCountResponse(
                rs.getString("event_type"),
                rs.getString("category"),
                rs.getLong("event_count"),
                rs.getLong("unique_subjects")
            ),
            utc(from),
            utc(to)
        );
    }

    private OffsetDateTime utc(Instant value) {
        return OffsetDateTime.ofInstant(
                value, ZoneOffset.UTC);
    }
}
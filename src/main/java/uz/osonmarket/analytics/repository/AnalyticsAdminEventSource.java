package uz.osonmarket.analytics.repository;

import org.springframework.jdbc.core.JdbcTemplate;

final class AnalyticsAdminEventSource {

    private AnalyticsAdminEventSource() {
    }

    static String sql(JdbcTemplate jdbc) {

        String client = """
            SELECT
                e.event_id,
                e.session_id,
                e.sequence_no,
                e.event_type,
                e.occurred_at,
                e.received_at,
                e.screen_code,
                e.element_code,
                e.product_id,
                e.category_id,
                e.variant_id,
                e.image_id,
                e.search_id,
                e.result_count,
                e.result_position,
                e.duration_ms,
                e.image_position,
                e.zoom_level,
                e.scroll_percent,
                e.quantity,
                e.product_snapshot_id,
                s.subject_id,
                s.channel,
                s.language
            FROM public.analytics_events e
            JOIN public.analytics_sessions s
                ON s.id = e.session_id
            WHERE e.event_type NOT IN (
                'ORDER_CREATED',
                'ORDER_CANCELLED',
                'ORDER_COMPLETED',
                'PAYMENT_SUCCEEDED',
                'PAYMENT_FAILED',
                'PAYMENT_CANCELLED',
                'CHAT_MESSAGE_SENT',
                'CHAT_MESSAGE_DELETED',
                'CHAT_VOICE_SENT',
                'CHAT_ATTACHMENT_SENT',
                'CHAT_REACTION_ADDED',
                'PROFILE_UPDATED',
                'AVATAR_CHANGED',
                'LOGIN_SUCCEEDED'
            )
            """;

        boolean exists = Boolean.TRUE.equals(
            jdbc.queryForObject(
                "SELECT to_regclass('public.analytics_server_events') IS NOT NULL",
                Boolean.class));

        if (!exists) {
            return client;
        }

        boolean hasProductContext = Boolean.TRUE.equals(
            jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.columns
                    WHERE table_schema = 'public'
                      AND table_name = 'analytics_server_events'
                      AND column_name = 'product_id'
                )
                """, Boolean.class));

        String productContext = hasProductContext
            ? "product_id"
            : "NULL::uuid";

        return client + """
            UNION ALL

            SELECT
                event_id,
                NULL::uuid AS session_id,
                NULL::bigint AS sequence_no,
                event_type,
                occurred_at,
                received_at,
                NULL AS screen_code,
                NULL AS element_code,
                %s AS product_id,
                NULL::uuid AS category_id,
                NULL::uuid AS variant_id,
                NULL::uuid AS image_id,
                NULL::uuid AS search_id,
                NULL AS result_count,
                NULL AS result_position,
                NULL AS duration_ms,
                NULL AS image_position,
                NULL AS zoom_level,
                NULL AS scroll_percent,
                NULL AS quantity,
                NULL::uuid AS product_snapshot_id,
                subject_id,
                NULL AS channel,
                NULL AS language
            FROM public.analytics_server_events
            """.formatted(productContext);
    }
}
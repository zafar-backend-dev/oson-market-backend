package uz.osonmarket.analytics.repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsAdvertisementReportRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAdvertisementStatisticsResponse;

@Repository
public class AnalyticsAdminAdvertisementRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminAdvertisementRepository(
            JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String METRICS = """
        COUNT(*) FILTER (
            WHERE event_type = 'ADVERTISEMENT_VIEWED'
        ) AS views,

        COUNT(DISTINCT subject_id) FILTER (
            WHERE event_type = 'ADVERTISEMENT_VIEWED'
        ) AS unique_viewers,

        COUNT(*) FILTER (
            WHERE event_type = 'ADVERTISEMENT_CLICKED'
        ) AS clicks,

        COUNT(DISTINCT subject_id) FILTER (
            WHERE event_type = 'ADVERTISEMENT_CLICKED'
        ) AS unique_clickers,

        COALESCE(SUM(duration_ms) FILTER (
            WHERE event_type =
                'ADVERTISEMENT_VIEW_DURATION'
        ), 0) AS total_duration,

        COUNT(*) FILTER (
            WHERE event_type = 'ADVERTISEMENT_CLOSED'
        ) AS closed,

        COUNT(*) FILTER (
            WHERE event_type =
                'ADVERTISEMENT_VIDEO_STARTED'
        ) AS video_started,

        COUNT(*) FILTER (
            WHERE event_type =
                'ADVERTISEMENT_VIDEO_COMPLETED'
        ) AS video_completed
        """;

    private static BigDecimal divide(
            long numerator,
            long denominator,
            boolean percent) {

        if (denominator <= 0) {
            return null;
        }

        BigDecimal value =
            BigDecimal.valueOf(numerator);

        if (percent) {
            value = value.multiply(
                BigDecimal.valueOf(100));
        }

        return value.divide(
            BigDecimal.valueOf(denominator),
            2,
            RoundingMode.HALF_UP
        );
    }

    private static final RowMapper<
        AnalyticsAdvertisementStatisticsResponse
    > MAPPER = (rs, row) -> {

        long views = rs.getLong("views");
        long clicks = rs.getLong("clicks");
        long duration = rs.getLong("total_duration");
        long started = rs.getLong("video_started");
        long completed = rs.getLong("video_completed");

        return new AnalyticsAdvertisementStatisticsResponse(
            rs.getObject("advertisement_id", UUID.class),
            rs.getString("channel"),
            rs.getString("placement"),
            rs.getString("day"),
            views,
            rs.getLong("unique_viewers"),
            clicks,
            rs.getLong("unique_clickers"),
            duration,
            rs.getLong("closed"),
            started,
            completed,
            divide(clicks, views, true),
            divide(duration, views, false),
            divide(completed, started, true)
        );
    };

    private record Query(
        String sql,
        List<Object> args
    ) {
    }

    public boolean schemaAvailable() {

        return Boolean.TRUE.equals(
            jdbc.queryForObject("""
                SELECT COUNT(*) = 2
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'analytics_events'
                  AND column_name IN (
                      'advertisement_id',
                      'advertisement_placement'
                  )
                """, Boolean.class)
        );
    }

    private Query filtered(
            AnalyticsAdvertisementReportRequest request) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH filtered AS (
                SELECT
                    e.advertisement_id,
                    e.advertisement_placement AS placement,
                    e.event_type,
                    e.duration_ms,
                    e.occurred_at,
                    s.subject_id,
                    s.channel
                FROM public.analytics_events e
                JOIN public.analytics_sessions s
                    ON s.id = e.session_id
                WHERE e.occurred_at >= ?
                  AND e.occurred_at < ?
                  AND e.advertisement_id IS NOT NULL
                  AND e.advertisement_placement IS NOT NULL
                  AND e.event_type IN (
                      'ADVERTISEMENT_VIEWED',
                      'ADVERTISEMENT_CLICKED',
                      'ADVERTISEMENT_CLOSED',
                      'ADVERTISEMENT_VIEW_DURATION',
                      'ADVERTISEMENT_VIDEO_STARTED',
                      'ADVERTISEMENT_VIDEO_COMPLETED'
                  )
            """);

        args.add(OffsetDateTime.ofInstant(
            request.from(), ZoneOffset.UTC));

        args.add(OffsetDateTime.ofInstant(
            request.to(), ZoneOffset.UTC));

        if (request.advertisementId() != null) {
            sql.append(" AND e.advertisement_id = ? ");
            args.add(request.advertisementId());
        }

        if (request.channel() != null) {
            sql.append(" AND s.channel = ? ");
            args.add(request.channel());
        }

        if (request.placement() != null) {
            sql.append(
                " AND e.advertisement_placement = ? ");
            args.add(request.placement());
        }

        sql.append(") ");

        return new Query(sql.toString(), args);
    }

    public AnalyticsAdvertisementStatisticsResponse summary(
            AnalyticsAdvertisementReportRequest request) {

        Query query = filtered(request);

        return jdbc.queryForObject(
            query.sql() + """
                SELECT
                    NULL::uuid AS advertisement_id,
                    NULL::text AS channel,
                    NULL::text AS placement,
                    NULL::text AS day,
                """ + METRICS + " FROM filtered ",
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsAdvertisementStatisticsResponse>
            campaigns(
                AnalyticsAdvertisementReportRequest request) {

        Query query = filtered(request);

        var args = new ArrayList<>(query.args());

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            query.sql() + """
                SELECT
                    advertisement_id,
                    NULL::text AS channel,
                    NULL::text AS placement,
                    NULL::text AS day,
                """ + METRICS + """
                FROM filtered
                GROUP BY advertisement_id
                ORDER BY views DESC,
                         clicks DESC,
                         advertisement_id
                LIMIT ?
                OFFSET ?
                """,
            MAPPER,
            args.toArray()
        );
    }

    public List<AnalyticsAdvertisementStatisticsResponse>
            channels(
                AnalyticsAdvertisementReportRequest request) {

        Query query = filtered(request);

        return jdbc.query(
            query.sql() + """
                SELECT
                    NULL::uuid AS advertisement_id,
                    channel,
                    NULL::text AS placement,
                    NULL::text AS day,
                """ + METRICS + """
                FROM filtered
                GROUP BY channel
                ORDER BY views DESC, channel
                """,
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsAdvertisementStatisticsResponse>
            placements(
                AnalyticsAdvertisementReportRequest request) {

        Query query = filtered(request);

        return jdbc.query(
            query.sql() + """
                SELECT
                    NULL::uuid AS advertisement_id,
                    NULL::text AS channel,
                    placement,
                    NULL::text AS day,
                """ + METRICS + """
                FROM filtered
                GROUP BY placement
                ORDER BY views DESC, placement
                """,
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsAdvertisementStatisticsResponse>
            daily(
                AnalyticsAdvertisementReportRequest request) {

        Query query = filtered(request);

        return jdbc.query(
            query.sql() + """
                SELECT
                    NULL::uuid AS advertisement_id,
                    NULL::text AS channel,
                    NULL::text AS placement,
                    TO_CHAR(
                        occurred_at AT TIME ZONE 'Asia/Tashkent',
                        'YYYY-MM-DD'
                    ) AS day,
                """ + METRICS + """
                FROM filtered
                GROUP BY day
                ORDER BY day
                """,
            MAPPER,
            query.args().toArray()
        );
    }
}
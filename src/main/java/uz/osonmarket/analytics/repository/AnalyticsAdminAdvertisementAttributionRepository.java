package uz.osonmarket.analytics.repository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import uz.osonmarket.analytics.dto.request.AnalyticsAdvertisementAttributionRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsAdvertisementAttributionResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsAdvertisementConversionResponse;
import uz.osonmarket.analytics.validation.AnalyticsConsentValidator;

@Repository
public class AnalyticsAdminAdvertisementAttributionRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminAdvertisementAttributionRepository(
            JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private record Query(
        String sql,
        List<Object> args
    ) {}

    public boolean schemaAvailable() {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT
                to_regclass(
                    'public.analytics_advertisement_clicks'
                ) IS NOT NULL
                AND to_regclass(
                    'public.analytics_advertisement_attributions'
                ) IS NOT NULL
                AND to_regclass(
                    'public.payment_ledger_entries'
                ) IS NOT NULL
                AND to_regclass(
                    'public.payment_transactions'
                ) IS NOT NULL
                AND to_regclass(
                    'public.payments'
                ) IS NOT NULL
                AND to_regclass(
                    'public.orders'
                ) IS NOT NULL
            """, Boolean.class));
    }

    private static OffsetDateTime utc(Instant value) {
        return OffsetDateTime.ofInstant(
            value, ZoneOffset.UTC);
    }

    private Query filtered(
            AnalyticsAdvertisementAttributionRequest request,
            Instant asOf) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH eligible_orders AS (
                SELECT
                    o.id AS order_id,
                    o.currency_code AS currency,
                    o.grand_total AS order_total,
                    o.status AS order_status,
                    k.advertisement_id

                FROM public.analytics_advertisement_attributions a

                JOIN public.analytics_advertisement_clicks k
                    ON k.click_event_id = a.click_event_id
                    AND k.subject_id = a.subject_id

                JOIN public.analytics_subjects s
                    ON s.id = a.subject_id

                JOIN public.analytics_consents c
                    ON c.subject_id = s.id

                JOIN public.orders o
                    ON o.id = a.order_id
                    AND o.user_id = s.user_id

                JOIN public.users u
                    ON u.id = s.user_id

                WHERE o.placed_at >= ?
                  AND o.placed_at < ?
                  AND o.placed_at <= ?
                  AND o.reviewer_test_order IS FALSE
                  AND u.role = 'USER'
                  AND u.status = 'ACTIVE'
                  AND c.analytics_allowed IS TRUE
                  AND c.policy_version = ?
                  AND c.updated_at <= k.clicked_at
                  AND k.clicked_at <= o.placed_at
                  AND k.clicked_at >=
                      o.placed_at - INTERVAL '168 hours'
                  AND a.attribution_model = 'LAST_VERIFIED_CLICK'
                  AND o.currency_code IS NOT NULL
                  AND o.grand_total IS NOT NULL
            """);

        args.add(utc(request.from()));
        args.add(utc(request.to()));
        args.add(utc(asOf));
        args.add(
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION);

        if (request.advertisementId() != null) {
            sql.append(" AND k.advertisement_id = ? ");
            args.add(request.advertisementId());
        }

        if (request.channel() != null) {
            sql.append(" AND k.channel = ? ");
            args.add(request.channel());
        }

        if (request.placement() != null) {
            sql.append(" AND k.placement = ? ");
            args.add(request.placement());
        }

        sql.append("""
            ),

            financial AS (
                SELECT
                    o.order_id,

                    SUM(l.gross) FILTER (
                        WHERE t.currency = o.currency
                          AND p.currency = o.currency
                    ) AS captured,

                    SUM(l.refunded) FILTER (
                        WHERE t.currency = o.currency
                          AND p.currency = o.currency
                    ) AS refunded,

                    COUNT(*) FILTER (
                        WHERE t.currency IS DISTINCT FROM o.currency
                           OR p.currency IS DISTINCT FROM o.currency
                    ) AS currency_mismatches

                FROM eligible_orders o

                JOIN public.payments p
                    ON p.order_id = o.order_id

                JOIN public.payment_transactions t
                    ON t.payment_id = p.id

                JOIN public.payment_ledger_entries l
                    ON l.id = t.id

                WHERE t.recorded_at <= ?

                GROUP BY o.order_id
            ),

            totals AS (
                SELECT
                    o.*,

                    COALESCE(f.captured, 0) AS captured,
                    COALESCE(f.refunded, 0) AS refunded,

                    COALESCE(f.captured, 0)
                        - COALESCE(f.refunded, 0)
                        AS net_received,

                    COALESCE(
                        f.currency_mismatches, 0
                    ) AS currency_mismatches

                FROM eligible_orders o

                LEFT JOIN financial f
                    ON f.order_id = o.order_id
            )
            """);

        args.add(utc(asOf));

        return new Query(sql.toString(), args);
    }

    private static final String METRICS = """
        COUNT(*) AS attributed_orders,

        COUNT(*) FILTER (
            WHERE currency_mismatches = 0
              AND order_total > 0
              AND net_received >= order_total
        ) AS fully_paid_orders,

        COUNT(*) FILTER (
            WHERE currency_mismatches = 0
              AND net_received > 0
              AND net_received < order_total
        ) AS partially_paid_orders,

        COUNT(*) FILTER (
            WHERE order_status = 'CANCELLED'
        ) AS cancelled_orders,

        COUNT(*) FILTER (
            WHERE order_status IN (
                'DELIVERED', 'PICKED_UP'
            )
        ) AS completed_orders,

        COUNT(*) FILTER (
            WHERE currency_mismatches > 0
        ) AS currency_mismatch_orders,

        SUM(order_total) AS order_value,

        SUM(captured) AS captured_amount,

        SUM(refunded) AS refunded_amount,

        SUM(net_received) AS net_received_amount
        """;

    private static final RowMapper<
        AnalyticsAdvertisementAttributionResponse
    > MAPPER = (rs, row) ->
        new AnalyticsAdvertisementAttributionResponse(
            rs.getObject("advertisement_id", UUID.class),
            rs.getString("currency"),
            rs.getLong("attributed_orders"),
            rs.getLong("fully_paid_orders"),
            rs.getLong("partially_paid_orders"),
            rs.getLong("cancelled_orders"),
            rs.getLong("completed_orders"),
            rs.getLong("currency_mismatch_orders"),
            rs.getBigDecimal("order_value"),
            rs.getBigDecimal("captured_amount"),
            rs.getBigDecimal("refunded_amount"),
            rs.getBigDecimal("net_received_amount")
        );

    public List<AnalyticsAdvertisementAttributionResponse>
            totals(
                AnalyticsAdvertisementAttributionRequest request,
                Instant asOf) {

        Query query = filtered(request, asOf);

        return jdbc.query(
            query.sql() + """
                SELECT
                    NULL::uuid AS advertisement_id,
                    currency,
                """ + METRICS + """
                FROM totals
                GROUP BY currency
                ORDER BY currency
                """,
            MAPPER,
            query.args().toArray()
        );
    }

    public List<AnalyticsAdvertisementAttributionResponse>
            campaigns(
                AnalyticsAdvertisementAttributionRequest request,
                Instant asOf) {

        Query query = filtered(request, asOf);

        var args = new ArrayList<>(query.args());

        args.add(request.size() + 1);
        args.add((long) request.page() * request.size());

        return jdbc.query(
            query.sql() + """
                SELECT
                    advertisement_id,
                    currency,
                """ + METRICS + """
                FROM totals
                GROUP BY advertisement_id, currency
                ORDER BY
                    attributed_orders DESC,
                    advertisement_id,
                    currency
                LIMIT ?
                OFFSET ?
                """,
            MAPPER,
            args.toArray()
        );
    }

    public long verifiedClicks(
            AnalyticsAdvertisementAttributionRequest request,
            Instant asOf) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            SELECT COUNT(*)

            FROM public.analytics_advertisement_clicks k

            JOIN public.analytics_subjects s
                ON s.id = k.subject_id

            JOIN public.analytics_consents c
                ON c.subject_id = s.id

            JOIN public.users u
                ON u.id = s.user_id

            WHERE k.clicked_at >= ?
              AND k.clicked_at < ?
              AND k.clicked_at <= ?
              AND c.analytics_allowed IS TRUE
              AND c.policy_version = ?
              AND c.updated_at <= k.clicked_at
              AND u.role = 'USER'
              AND u.status = 'ACTIVE'
            """);

        args.add(utc(request.from()));
        args.add(utc(request.to()));
        args.add(utc(asOf));
        args.add(
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION);

        if (request.advertisementId() != null) {
            sql.append(" AND k.advertisement_id = ? ");
            args.add(request.advertisementId());
        }

        if (request.channel() != null) {
            sql.append(" AND k.channel = ? ");
            args.add(request.channel());
        }

        if (request.placement() != null) {
            sql.append(" AND k.placement = ? ");
            args.add(request.placement());
        }

        Long result = jdbc.queryForObject(
            sql.toString(),
            Long.class,
            args.toArray()
        );

        return result == null ? 0L : result;
    }

    public AnalyticsAdvertisementConversionResponse conversion(
            AnalyticsAdvertisementAttributionRequest request,
            Instant asOf) {

        var args = new ArrayList<Object>();

        var sql = new StringBuilder("""
            WITH eligible_clicks AS (
                SELECT
                    k.click_event_id,
                    k.subject_id,
                    k.clicked_at,
                    s.user_id

                FROM public.analytics_advertisement_clicks k

                JOIN public.analytics_subjects s
                    ON s.id = k.subject_id

                JOIN public.analytics_consents c
                    ON c.subject_id = s.id

                JOIN public.users u
                    ON u.id = s.user_id

                WHERE k.clicked_at >= ?
                  AND k.clicked_at < ?
                  AND k.clicked_at <= ?
                  AND c.analytics_allowed IS TRUE
                  AND c.policy_version = ?
                  AND c.updated_at <= k.clicked_at
                  AND u.role = 'USER'
                  AND u.status = 'ACTIVE'
            """);

        args.add(utc(request.from()));
        args.add(utc(request.to()));
        args.add(utc(asOf));

        args.add(
            AnalyticsConsentValidator.CURRENT_POLICY_VERSION);

        if (request.advertisementId() != null) {
            sql.append(" AND k.advertisement_id = ? ");
            args.add(request.advertisementId());
        }

        if (request.channel() != null) {
            sql.append(" AND k.channel = ? ");
            args.add(request.channel());
        }

        if (request.placement() != null) {
            sql.append(" AND k.placement = ? ");
            args.add(request.placement());
        }

        sql.append("""
            ),

            mature_clicks AS (
                SELECT *

                FROM eligible_clicks

                WHERE clicked_at <=
                    CAST(? AS timestamptz)
                    - INTERVAL '168 hours'
            ),

            conversions AS (
                SELECT
                    k.click_event_id,

                    COUNT(DISTINCT o.id)
                        AS order_count

                FROM mature_clicks k

                JOIN public.analytics_advertisement_attributions a
                    ON a.click_event_id = k.click_event_id
                    AND a.subject_id = k.subject_id

                JOIN public.orders o
                    ON o.id = a.order_id
                    AND o.user_id = k.user_id

                WHERE o.reviewer_test_order IS FALSE
                  AND o.placed_at >= k.clicked_at
                  AND o.placed_at <=
                      k.clicked_at + INTERVAL '168 hours'
                  AND o.placed_at <= ?

                GROUP BY k.click_event_id
            )

            SELECT
                (
                    SELECT COUNT(*)
                    FROM eligible_clicks
                ) AS verified_clicks,

                (
                    SELECT COUNT(*)
                    FROM mature_clicks
                ) AS mature_clicks,

                COUNT(*) AS converted_clicks,

                COALESCE(
                    SUM(order_count), 0
                ) AS attributed_orders

            FROM conversions
            """);

        args.add(utc(asOf));
        args.add(utc(asOf));

        return jdbc.queryForObject(
            sql.toString(),
            (rs, row) -> {

                long verified =
                    rs.getLong("verified_clicks");

                long mature =
                    rs.getLong("mature_clicks");

                long converted =
                    rs.getLong("converted_clicks");

                BigDecimal percent = mature == 0
                    ? null
                    : BigDecimal.valueOf(converted)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(
                            BigDecimal.valueOf(mature),
                            2,
                            RoundingMode.HALF_UP
                        );

                return new AnalyticsAdvertisementConversionResponse(
                    verified,
                    mature,
                    verified - mature,
                    converted,
                    rs.getLong("attributed_orders"),
                    percent
                );
            },
            args.toArray()
        );
    }
}
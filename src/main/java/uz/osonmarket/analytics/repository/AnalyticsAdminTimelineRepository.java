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

import uz.osonmarket.analytics.dto.request.AnalyticsTimelineRequest;
import uz.osonmarket.analytics.dto.response.AnalyticsTimelineEventResponse;
import uz.osonmarket.analytics.dto.response.AnalyticsTimelineProductResponse;

@Repository
public class AnalyticsAdminTimelineRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsAdminTimelineRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    public List<AnalyticsTimelineEventResponse> find(
            UUID subjectId,
            AnalyticsTimelineRequest request) {

        StringBuilder sql = new StringBuilder("""
            SELECT
                e.event_id,
                e.session_id,
                e.sequence_no,
                e.event_type,
                t.category AS event_category,
                e.occurred_at,
                e.received_at,
                e.channel,
                e.language,
                e.screen_code,
                e.element_code,
                e.product_id,
                e.category_id,
                e.variant_id,
                e.image_id,
                e.search_id,
                q.catalog_keyword,
                e.result_count,
                e.result_position,
                e.duration_ms,
                e.image_position,
                e.zoom_level,
                e.scroll_percent,
                e.quantity,

                p.id AS snapshot_id,
                p.product_id AS snapshot_product_id,
                p.product_slug,
                p.product_title_uz,
                p.product_title_ru,
                p.brand_id,
                p.brand_name,
                p.category_id AS snapshot_category_id,
                p.category_name_uz,
                p.category_name_ru,
                p.variant_id AS snapshot_variant_id,
                p.variant_title_uz,
                p.variant_title_ru,
                p.image_id AS snapshot_image_id,
                p.image_media_id,
                p.image_position AS snapshot_image_position,
                p.regular_price,
                p.sale_price,
                p.currency_code,
                p.captured_at

            FROM (%s) e

            JOIN public.analytics_event_types t
                ON t.code = e.event_type

            LEFT JOIN public.analytics_searches q
                ON q.id = e.search_id
                AND q.session_id = e.session_id

            LEFT JOIN public.analytics_product_snapshots p
                ON p.id = e.product_snapshot_id
                AND p.session_id = e.session_id
                AND p.product_id = e.product_id

            WHERE e.subject_id = ?
              AND e.occurred_at >= ?
              AND e.occurred_at < ?
            """.formatted(AnalyticsAdminEventSource.sql(jdbc)));

        List<Object> args = new ArrayList<>();

        args.add(subjectId);
        args.add(utc(request.from()));
        args.add(utc(request.to()));

        filter(
            sql, args,
            "e.session_id",
            request.sessionId());

        filter(
            sql, args,
            "e.channel",
            request.channel());

        filter(
            sql, args,
            "e.event_type",
            request.eventType());

        filter(
            sql, args,
            "t.category",
            request.eventCategory());

        filter(
            sql, args,
            "e.product_id",
            request.productId());

        filter(
            sql, args,
            "e.image_id",
            request.imageId());

        filter(
            sql, args,
            "e.search_id",
            request.searchId());

        if (request.cursorTime() != null) {

            sql.append("""
                AND (e.occurred_at, e.event_id) < (?, ?)
                """);

            args.add(utc(request.cursorTime()));
            args.add(request.cursorEventId());
        }

        sql.append("""
            ORDER BY
                e.occurred_at DESC,
                e.event_id DESC
            LIMIT ?
            """);

        args.add(request.size() + 1);

        return jdbc.query(
            sql.toString(),
            (rs, row) -> mapEvent(rs),
            args.toArray()
        );
    }

    private AnalyticsTimelineEventResponse mapEvent(
            ResultSet rs) throws SQLException {

        return new AnalyticsTimelineEventResponse(
            uuid(rs, "event_id"),
            uuid(rs, "session_id"),
            rs.getObject("sequence_no", Long.class),
            rs.getString("event_type"),
            rs.getString("event_category"),
            instant(rs, "occurred_at"),
            instant(rs, "received_at"),
            rs.getString("channel"),
            rs.getString("language"),
            rs.getString("screen_code"),
            rs.getString("element_code"),
            uuid(rs, "product_id"),
            uuid(rs, "category_id"),
            uuid(rs, "variant_id"),
            uuid(rs, "image_id"),
            uuid(rs, "search_id"),
            rs.getString("catalog_keyword"),
            rs.getObject("result_count", Integer.class),
            rs.getObject("result_position", Integer.class),
            rs.getObject("duration_ms", Long.class),
            rs.getObject("image_position", Integer.class),
            rs.getBigDecimal("zoom_level"),
            rs.getObject("scroll_percent", Integer.class),
            rs.getObject("quantity", Integer.class),
            mapProduct(rs)
        );
    }

    private AnalyticsTimelineProductResponse mapProduct(
            ResultSet rs) throws SQLException {

        UUID snapshotId = uuid(rs, "snapshot_id");

        if (snapshotId == null) {
            return null;
        }

        return new AnalyticsTimelineProductResponse(
            snapshotId,
            uuid(rs, "snapshot_product_id"),
            rs.getString("product_slug"),
            rs.getString("product_title_uz"),
            rs.getString("product_title_ru"),
            uuid(rs, "brand_id"),
            rs.getString("brand_name"),
            uuid(rs, "snapshot_category_id"),
            rs.getString("category_name_uz"),
            rs.getString("category_name_ru"),
            uuid(rs, "snapshot_variant_id"),
            rs.getString("variant_title_uz"),
            rs.getString("variant_title_ru"),
            uuid(rs, "snapshot_image_id"),
            uuid(rs, "image_media_id"),
            rs.getObject(
                "snapshot_image_position",
                Integer.class),
            rs.getBigDecimal("regular_price"),
            rs.getBigDecimal("sale_price"),
            rs.getString("currency_code"),
            instant(rs, "captured_at")
        );
    }

    private void filter(
            StringBuilder sql,
            List<Object> args,
            String column,
            Object value) {

        if (value != null) {

            sql.append(" AND ")
                .append(column)
                .append(" = ? ");

            args.add(value);
        }
    }

    private UUID uuid(
            ResultSet rs,
            String column) throws SQLException {

        return rs.getObject(column, UUID.class);
    }

    private Instant instant(
            ResultSet rs,
            String column) throws SQLException {

        OffsetDateTime value = rs.getObject(
            column, OffsetDateTime.class);

        return value == null
            ? null
            : value.toInstant();
    }

    private OffsetDateTime utc(Instant value) {

        return OffsetDateTime.ofInstant(
            value, ZoneOffset.UTC);
    }
}
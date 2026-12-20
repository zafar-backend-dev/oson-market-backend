package uz.osonmarket.analytics.repository;

import java.util.UUID;
import java.util.Optional;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsProductSnapshotRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsProductSnapshotRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    public Optional<UUID> capture(
            UUID sessionId,
            UUID productId,
            UUID categoryId,
            UUID variantId,
            UUID imageId,
            java.time.Instant occurredAt) {

        UUID snapshotId = UUID.randomUUID();

        var rows = jdbc.query("""
            WITH requested AS (
                SELECT
                    CAST(? AS uuid) AS snapshot_id,
                    CAST(? AS uuid) AS session_id,
                    CAST(? AS uuid) AS product_id,
                    CAST(? AS uuid) AS category_id,
                    CAST(? AS uuid) AS variant_id,
                    CAST(? AS uuid) AS image_id,
                    CAST(? AS timestamptz) AS occurred_at
            )
            INSERT INTO public.analytics_product_snapshots (
                id,
                session_id,
                product_id,
                product_slug,
                product_title_uz,
                product_title_ru,
                brand_id,
                brand_name,
                category_id,
                category_name_uz,
                category_name_ru,
                variant_id,
                variant_title_uz,
                variant_title_ru,
                image_id,
                image_media_id,
                image_position,
                regular_price,
                sale_price,
                currency_code
            )
            SELECT
                r.snapshot_id,
                r.session_id,
                p.id,
                p.slug,
                pu.title,
                pr.title,
                b.id,
                b.name,
                c.id,
                cu.name,
                cr.name,
                v.id,
                v.title_uz,
                v.title_ru,
                i.id,
                i.media_id,
                i.image_position,
                vp.regular_price,
                vp.sale_price,
                vp.currency_code

            FROM requested r

            JOIN public.products p
                ON p.id = r.product_id

            LEFT JOIN public.brands b
                ON b.id = p.brand_id

            LEFT JOIN public.product_translations pu
                ON pu.product_id = p.id
                AND pu.language_code = 'uz'

            LEFT JOIN public.product_translations pr
                ON pr.product_id = p.id
                AND pr.language_code = 'ru'

            LEFT JOIN LATERAL (
                SELECT c0.id
                FROM public.categories c0
                WHERE (
                    r.category_id IS NOT NULL
                    AND c0.id = r.category_id
                ) OR (
                    r.category_id IS NULL
                    AND EXISTS (
                        SELECT 1
                        FROM public.product_categories pc
                        WHERE pc.product_id = p.id
                          AND pc.category_id = c0.id
                    )
                )
                ORDER BY c0.sort_order NULLS LAST, c0.id
                LIMIT 1
            ) c ON TRUE

            LEFT JOIN public.category_translations cu
                ON cu.category_id = c.id
                AND cu.language_code = 'uz'

            LEFT JOIN public.category_translations cr
                ON cr.category_id = c.id
                AND cr.language_code = 'ru'

            LEFT JOIN LATERAL (
                SELECT v0.*
                FROM public.product_variants v0
                WHERE v0.product_id = p.id
                  AND (
                    v0.status IS NULL
                    OR v0.status IN ('ACTIVE', 'PUBLISHED')
                  )
                  AND (
                    r.variant_id IS NULL
                    OR v0.id = r.variant_id
                  )
                  AND (
                    r.image_id IS NULL
                    OR EXISTS (
                        SELECT 1
                        FROM public.product_variant_images im
                        WHERE im.variant_id = v0.id
                          AND im.id = r.image_id
                    )
                  )
                ORDER BY
                    v0.is_default DESC NULLS LAST,
                    v0.id
                LIMIT 1
            ) v ON TRUE

            LEFT JOIN LATERAL (
                SELECT ranked.*
                FROM (
                    SELECT
                        im.id,
                        im.media_id,
                        im.is_primary,
                        (
                            ROW_NUMBER() OVER (
                                ORDER BY
                                    im.sort_order NULLS LAST,
                                    im.id
                            ) - 1
                        )::integer AS image_position
                    FROM public.product_variant_images im
                    WHERE im.variant_id = v.id
                ) ranked
                WHERE r.image_id IS NULL
                   OR ranked.id = r.image_id
                ORDER BY
                    ranked.is_primary DESC NULLS LAST,
                    ranked.image_position
                LIMIT 1
            ) i ON TRUE

            LEFT JOIN LATERAL (
                SELECT
                    price.regular_price,
                    price.sale_price,
                    price.currency_code
                FROM public.variant_prices price
                WHERE price.variant_id = v.id
                  AND price.valid_from <= r.occurred_at
                  AND (
                    price.valid_to IS NULL
                    OR price.valid_to > r.occurred_at
                  )
                ORDER BY price.valid_from DESC, price.id
                LIMIT 1
            ) vp ON TRUE

            WHERE p.status IN ('ACTIVE', 'PUBLISHED')
              AND (r.variant_id IS NULL OR v.id IS NOT NULL)
              AND (r.image_id IS NULL OR i.id IS NOT NULL)

            RETURNING id
            """,
            (rs, row) -> rs.getObject("id", UUID.class),
            snapshotId,
            sessionId,
            productId,
            categoryId,
            variantId,
            imageId,
            OffsetDateTime.ofInstant(
                occurredAt, ZoneOffset.UTC)
        );

        return rows.stream().findFirst();
    }

    public boolean attachToEvent(
            UUID sessionId,
            UUID eventId,
            UUID snapshotId) {

        return jdbc.update("""
            UPDATE public.analytics_events e
            SET product_snapshot_id = ?
            FROM public.analytics_product_snapshots s
            WHERE e.event_id = ?
              AND e.session_id = ?
              AND e.product_snapshot_id IS NULL
              AND s.id = ?
              AND s.session_id = e.session_id
              AND s.product_id = e.product_id
            """,
            snapshotId,
            eventId,
            sessionId,
            snapshotId
        ) == 1;
    }
}
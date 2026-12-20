package uz.osonmarket.analytics.repository;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsCatalogRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsCatalogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean productExists(UUID productId) {

        return exists("""
            SELECT EXISTS (
                SELECT 1
                FROM public.products
                WHERE id = ?
                  AND status IN ('ACTIVE', 'PUBLISHED')
            )
            """, productId);
    }

    public boolean categoryExists(UUID categoryId) {

        return exists("""
            SELECT EXISTS (
                SELECT 1
                FROM public.categories
                WHERE id = ?
                  AND active = TRUE
            )
            """, categoryId);
    }

    public boolean variantBelongsToProduct(
            UUID variantId,
            UUID productId) {

        return exists("""
            SELECT EXISTS (
                SELECT 1
                FROM public.product_variants
                WHERE id = ?
                  AND product_id = ?
                  AND (
                    status IS NULL
                    OR status IN ('ACTIVE', 'PUBLISHED')
                  )
            )
            """, variantId, productId);
    }

    public boolean imageBelongsToProduct(
            UUID imageId,
            UUID productId) {

        return exists("""
            SELECT EXISTS (
                SELECT 1
                FROM public.product_variant_images i
                JOIN public.product_variants v
                    ON v.id = i.variant_id
                JOIN public.media_files m
                    ON m.id = i.media_id
                WHERE i.id = ?
                  AND v.product_id = ?
                  AND (
                    v.status IS NULL
                    OR v.status IN ('ACTIVE', 'PUBLISHED')
                  )
            )
            """, imageId, productId);
    }

    public boolean imageBelongsToVariant(
            UUID imageId,
            UUID variantId) {

        return exists("""
            SELECT EXISTS (
                SELECT 1
                FROM public.product_variant_images
                WHERE id = ?
                  AND variant_id = ?
            )
            """, imageId, variantId);
    }

    public boolean productBelongsToCategory(
            UUID productId,
            UUID categoryId) {

        return exists("""
            WITH RECURSIVE category_tree(id) AS (
                SELECT id
                FROM public.categories
                WHERE id = ?
                  AND active = TRUE

                UNION

                SELECT c.id
                FROM public.categories c
                JOIN category_tree t
                    ON c.parent_id = t.id
                WHERE c.active = TRUE
            )
            SELECT EXISTS (
                SELECT 1
                FROM public.product_categories pc
                JOIN category_tree t
                    ON t.id = pc.category_id
                WHERE pc.product_id = ?
            )
            """, categoryId, productId);
    }

    private boolean exists(
            String sql,
            Object... arguments) {

        return Boolean.TRUE.equals(
                jdbc.queryForObject(
                    sql,
                    Boolean.class,
                    arguments
                )
        );
    }
}
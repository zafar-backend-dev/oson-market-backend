package uz.osonmarket.catalog.views;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collections;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import uz.osonmarket.catalog.customer.tree.CatalogTreeService;
import uz.osonmarket.domain.catalog.Product;

@Service
public class ProductViewService {

    private final JdbcTemplate jdbc;
    private final EntityManager em;
    private final CatalogTreeService catalog;

    public ProductViewService(
            JdbcTemplate jdbc,
            EntityManager em,
            CatalogTreeService catalog) {

        this.jdbc = jdbc;
        this.em = em;
        this.catalog = catalog;
    }

    @Transactional
    public ViewResult register(
            UUID productId,
            UUID userId,
            UUID visitorId) {

        requireVisible(productId);

        if (visitorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST);
        }

        // Serialize counting for this product.
        jdbc.update("""
            INSERT INTO public.product_view_totals
                (product_id, view_count)
            VALUES (?, 0)
            ON CONFLICT (product_id) DO NOTHING
            """, productId);

        Long total = jdbc.queryForObject("""
            SELECT view_count
            FROM public.product_view_totals
            WHERE product_id = ?
            FOR UPDATE
            """, Long.class, productId);

        String guestKey = "guest:" + visitorId;

        String userKey = userId == null
                ? guestKey
                : "user:" + userId;

        Boolean recentlyCounted = jdbc.queryForObject("""
            SELECT EXISTS (
                SELECT 1
                FROM public.product_view_visitors
                WHERE product_id = ?
                  AND visitor_key IN (?, ?)
                  AND last_counted_at >
                      clock_timestamp() - INTERVAL '24 hours'
            )
            """,
            Boolean.class,
            productId,
            guestKey,
            userKey);

        if (Boolean.TRUE.equals(recentlyCounted)) {

            // Associate guest and authenticated identities
            // without increasing the total.
            if (userId != null) {
                jdbc.update("""
                    INSERT INTO public.product_view_visitors
                        (product_id, visitor_key, last_counted_at)
                    SELECT ?, ?, MAX(last_counted_at)
                    FROM public.product_view_visitors
                    WHERE product_id = ?
                      AND visitor_key IN (?, ?)
                    HAVING COUNT(*) > 0
                    ON CONFLICT (product_id, visitor_key)
                    DO UPDATE SET last_counted_at = GREATEST(
                        product_view_visitors.last_counted_at,
                        EXCLUDED.last_counted_at
                    )
                    """,
                    productId, userKey,
                    productId, guestKey, userKey);

                jdbc.update("""
                    INSERT INTO public.product_view_visitors
                        (product_id, visitor_key, last_counted_at)
                    SELECT product_id, ?, last_counted_at
                    FROM public.product_view_visitors
                    WHERE product_id = ?
                      AND visitor_key = ?
                    ON CONFLICT (product_id, visitor_key)
                    DO UPDATE SET last_counted_at = GREATEST(
                        product_view_visitors.last_counted_at,
                        EXCLUDED.last_counted_at
                    )
                    """, guestKey, productId, userKey);
            }

            return new ViewResult(productId, total, false);
        }

        saveVisitor(productId, guestKey);

        if (userId != null) {
            saveVisitor(productId, userKey);
        }

        Long updated = jdbc.queryForObject("""
            UPDATE public.product_view_totals
            SET view_count = view_count + 1
            WHERE product_id = ?
            RETURNING view_count
            """, Long.class, productId);

        return new ViewResult(productId, updated, true);
    }

    private void saveVisitor(UUID productId, String key) {

        jdbc.update("""
            INSERT INTO public.product_view_visitors
                (product_id, visitor_key, last_counted_at)
            VALUES (?, ?, clock_timestamp())
            ON CONFLICT (product_id, visitor_key)
            DO UPDATE SET
                last_counted_at = EXCLUDED.last_counted_at
            """, productId, key);
    }

    @Transactional(readOnly = true)
    public ViewResult count(UUID productId) {

        requireVisible(productId);

        Long total = jdbc.queryForObject("""
            SELECT COALESCE(
                (
                    SELECT view_count
                    FROM public.product_view_totals
                    WHERE product_id = ?
                ), 0
            )
            """, Long.class, productId);

        return new ViewResult(productId, total, false);
    }

    @Transactional(readOnly = true)
    public Map<UUID, Long> counts(List<UUID> ids) {

        if (ids == null || ids.size() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST);
        }

        Map<UUID, Long> result = new LinkedHashMap<>();

        for (UUID id : ids.stream().distinct().toList()) {
            Product product = em.find(Product.class, id);

            if (product != null && catalog.visible(product)) {
                result.put(id, 0L);
            }
        }

        if (result.isEmpty()) {
            return result;
        }

        String placeholders = String.join(
                ",",
                Collections.nCopies(result.size(), "?"));

        jdbc.query(
            "SELECT product_id, view_count " +
            "FROM public.product_view_totals " +
            "WHERE product_id IN (" + placeholders + ")",
            rs -> {
                result.put(
                    rs.getObject("product_id", UUID.class),
                    rs.getLong("view_count"));
            },
            result.keySet().toArray()
        );

        return result;
    }

    private void requireVisible(UUID productId) {

        Product product = em.find(Product.class, productId);

        if (product == null || !catalog.visible(product)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND);
        }
    }

    public record ViewResult(
            UUID productId,
            long viewCount,
            boolean counted) {
    }
}
package uz.osonmarket.catalog.favorite;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FavoriteRepository {

    private final JdbcTemplate db;

    public FavoriteRepository(JdbcTemplate db) {
        this.db = db;
    }

    public List<UUID> findAll(UUID userId) {
        return db.queryForList("""
            SELECT product_id
            FROM public.favorites
            WHERE user_id = ?
            ORDER BY product_id
            """, UUID.class, userId);
    }

    public boolean productExists(UUID productId) {
        return Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS (
                SELECT 1 FROM public.products WHERE id = ?
            )
            """, Boolean.class, productId));
    }

    public boolean userExists(UUID userId) {
        return Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS (
                SELECT 1 FROM public.users WHERE id = ?
            )
            """, Boolean.class, userId));
    }

    public boolean exists(UUID userId, UUID productId) {
        return Boolean.TRUE.equals(db.queryForObject("""
            SELECT EXISTS (
                SELECT 1 FROM public.favorites
                WHERE user_id = ? AND product_id = ?
            )
            """, Boolean.class, userId, productId));
    }

    public void add(UUID userId, UUID productId) {
        db.update("""
            INSERT INTO public.favorites (user_id, product_id)
            VALUES (?, ?)
            ON CONFLICT (user_id, product_id) DO NOTHING
            """, userId, productId);
    }

    public void remove(UUID userId, UUID productId) {
        db.update("""
            DELETE FROM public.favorites
            WHERE user_id = ? AND product_id = ?
            """, userId, productId);
    }
}

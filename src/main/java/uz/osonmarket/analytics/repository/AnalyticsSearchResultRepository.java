package uz.osonmarket.analytics.repository;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsSearchResultRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsSearchResultRepository(
            JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean save(
            UUID searchId,
            UUID sessionId,
            int position,
            UUID productId,
            UUID snapshotId) {

        int inserted = jdbc.update("""
            INSERT INTO public.analytics_search_results (
                search_id,
                session_id,
                result_position,
                product_id,
                product_snapshot_id
            )
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (
                search_id,
                result_position
            ) DO NOTHING
            """,
            searchId,
            sessionId,
            position,
            productId,
            snapshotId
        );

        return inserted == 1;
    }

    public boolean matches(
            UUID searchId,
            UUID sessionId,
            int position,
            UUID productId) {

        return Boolean.TRUE.equals(
            jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM public.analytics_search_results
                    WHERE search_id = ?
                      AND session_id = ?
                      AND result_position = ?
                      AND product_id = ?
                )
                """,
                Boolean.class,
                searchId,
                sessionId,
                position,
                productId
            )
        );
    }

    public int count(
            UUID searchId,
            UUID sessionId) {

        Integer result = jdbc.queryForObject("""
            SELECT COUNT(*)::integer
            FROM public.analytics_search_results
            WHERE search_id = ?
              AND session_id = ?
            """,
            Integer.class,
            searchId,
            sessionId
        );

        return result == null ? 0 : result;
    }

    public void updateSearch(
            UUID searchId,
            UUID sessionId,
            String keyword,
            int count) {

        jdbc.update("""
            UPDATE public.analytics_searches
            SET catalog_keyword =
                    COALESCE(catalog_keyword, ?),
                submitted_at =
                    COALESCE(
                        submitted_at,
                        CURRENT_TIMESTAMP
                    ),
                completed_at = CURRENT_TIMESTAMP,
                result_count = ?,
                status = CASE
                    WHEN ? = 0 THEN 'NO_RESULTS'
                    ELSE 'RESULTS'
                END
            WHERE id = ?
              AND session_id = ?
              AND status NOT IN (
                  'CLEARED',
                  'ABANDONED'
              )
            """,
            keyword,
            count,
            count,
            searchId,
            sessionId
        );
    }

    public void updateDisplayedPrice(
            UUID snapshotId,
            UUID sessionId,
            java.math.BigDecimal displayedPrice) {

        jdbc.update("""
            UPDATE public.analytics_product_snapshots
            SET regular_price = ?,
                sale_price = NULL,
                currency_code = CASE
                    WHEN ? IS NULL THEN NULL
                    ELSE 'UZS'
                END
            WHERE id = ?
              AND session_id = ?
            """,
            displayedPrice,
            displayedPrice,
            snapshotId,
            sessionId
        );
    }
}
package uz.osonmarket.analytics.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsSearchKeywordRepository {

    private final JdbcTemplate jdbc;

    public AnalyticsSearchKeywordRepository(
            JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }

    public Optional<String> findCatalogKeyword(
            String normalized) {

        List<String> matches = jdbc.query("""
            SELECT keyword
            FROM (
                SELECT LOWER(TRIM(ct.name)) AS keyword
                FROM public.category_translations ct
                JOIN public.categories c
                    ON c.id = ct.category_id
                WHERE c.active = TRUE
                  AND ct.language_code IN ('uz', 'ru')

                UNION

                SELECT LOWER(TRIM(b.name)) AS keyword
                FROM public.brands b
                WHERE b.active = TRUE
            ) catalog_keywords
            WHERE keyword = ?
            LIMIT 1
            """,
            (rs, row) -> rs.getString("keyword"),
            normalized
        );

        return matches.stream().findFirst();
    }
}
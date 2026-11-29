package uz.osonmarket.catalog.customer.tree;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogSearchService {
    private static final String QUERY = """
            select p.id, p.slug, coalesce(t.title, p.slug, cast(p.id as text)) as title,
                   t.short_description, image.id as image_id, price.amount, hit.correction, hit.exact_match
            from catalog_search_find(?, ?, ?) with ordinality hit
            join products p on p.id = hit.product_id
            left join lateral (
                select tr.title, tr.short_description from product_translations tr
                where tr.product_id=p.id and tr.language_code in ('uz','ru')
                order by (tr.language_code=?) desc, tr.language_code desc limit 1
            ) t on true
            left join lateral (
                select i.id from product_variants v join product_variant_images i on i.variant_id=v.id
                join media_files m on m.id=i.media_id
                where v.product_id=p.id and (v.status is null or v.status in ('ACTIVE','PUBLISHED'))
                order by v.is_default desc nulls last, i.is_primary desc nulls last, i.sort_order nulls last, i.id
                limit 1
            ) image on true
            left join lateral (
                select case when vp.sale_price>0 and vp.sale_price<vp.regular_price
                            then vp.sale_price else vp.regular_price end as amount
                from product_variants v join variant_prices vp on vp.variant_id=v.id
                where v.product_id=p.id and (v.status is null or v.status in ('ACTIVE','PUBLISHED'))
                  and vp.currency_code='UZS' and vp.regular_price>0
                  and (vp.valid_from is null or vp.valid_from<=now())
                  and (vp.valid_to is null or vp.valid_to>now())
                order by v.is_default desc nulls last, v.id, vp.valid_from desc nulls last, vp.id desc
                limit 1
            ) price on true
            order by hit.ordinality
            """;
    private final JdbcTemplate jdbc;

    public CatalogSearchService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true, timeout = 5)
    public Page find(String query, int page, int size, String language) {
        if (query.isBlank()) return new Page(List.of(), null, false, false);
        int limit = Math.max(1, Math.min(size, 50));
        int offset = Math.max(0, Math.min(page, 200)) * limit;
        var results = jdbc.query(QUERY, (rs, row) -> {
            var id = rs.getObject("id", UUID.class);
            var image = rs.getObject("image_id", UUID.class);
            return new Match(new Product(id, rs.getString("slug"), rs.getString("title"),
                    rs.getString("short_description"), image == null ? null : "/api/catalog/products/" + id + "/images/" + image,
                    rs.getBigDecimal("amount")), rs.getString("correction"), rs.getBoolean("exact_match"));
        }, query.substring(0, Math.min(query.length(), 160)), limit + 1, offset, "ru".equals(language) ? "ru" : "uz");
        var products = results.stream().limit(limit).map(Match::product).toList();
        String correction = results.stream().findFirst().map(Match::correction).orElse(null);
        boolean nearby = !results.isEmpty() && !results.get(0).exact();
        return new Page(products, correction, nearby, results.size() > limit && page < 200);
    }

    public record Product(UUID id, String slug, String title, String shortDescription, String imageUrl, BigDecimal price) {}
    public record Page(List<Product> products, String correction, boolean nearby, boolean hasMore) {}
    private record Match(Product product, String correction, boolean exact) {}
}

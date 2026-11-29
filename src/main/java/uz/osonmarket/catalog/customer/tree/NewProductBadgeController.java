package uz.osonmarket.catalog.customer.tree;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class NewProductBadgeController {
    private static final String KEY = "catalog.new-product-badge-days";
    private static final int DEFAULT_DAYS = 7;
    private static final int MAX_DAYS = 365;
    private final JdbcTemplate jdbc;

    public NewProductBadgeController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/catalog/new-product-badge")
    public ResponseEntity<Settings> read() {
        int days = jdbc.query("select value::text from system_settings where key = ?",
                (rs, row) -> parseDays(rs.getString(1)), KEY)
                .stream().findFirst().orElse(DEFAULT_DAYS);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Settings(days));
    }

    @PutMapping("/api/admin/catalog/new-product-badge")
    public Settings update(@RequestBody JsonNode body) {
        JsonNode value = body.path("days");
        if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 0 || value.intValue() > MAX_DAYS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "days must be an integer from 0 to 365");
        }
        int days = value.intValue();
        jdbc.update("""
                insert into system_settings(key, value, updated_at) values (?, to_jsonb(cast(? as integer)), now())
                on conflict (key) do update set value = excluded.value, updated_at = excluded.updated_at
                """, KEY, days);
        return new Settings(days);
    }

    private static int parseDays(String value) {
        try {
            int days = Integer.parseInt(value);
            return days >= 0 && days <= MAX_DAYS ? days : DEFAULT_DAYS;
        } catch (NumberFormatException ignored) {
            return DEFAULT_DAYS;
        }
    }

    public record Settings(int days) {}
}

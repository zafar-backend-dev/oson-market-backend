package uz.osonmarket.catalog.customer.tree;

import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogSearchController {
    private final CatalogSearchService search;

    public CatalogSearchController(CatalogSearchService search) {
        this.search = search;
    }

    @GetMapping("/api/catalog/search")
    public ResponseEntity<CatalogSearchService.Page> search(
            @RequestParam("q") String query, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, Locale locale) {
        return ResponseEntity.ok().varyBy(HttpHeaders.ACCEPT_LANGUAGE)
                .body(search.find(query, page, size, locale.getLanguage()));
    }
}

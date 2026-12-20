package uz.osonmarket.catalog.customer.tree;

import java.util.Locale;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import uz.osonmarket.analytics.search.AnalyticsCatalogSearchBridge;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CatalogSearchController {
    private final CatalogSearchService search;
    private final AnalyticsCatalogSearchBridge analytics;

    public CatalogSearchController(
            CatalogSearchService search,
            AnalyticsCatalogSearchBridge analytics) {
        this.search = search;
        this.analytics = analytics;
    }

    @GetMapping("/api/catalog/search")
    public ResponseEntity<CatalogSearchService.Page> search(
            @RequestParam("q") String query, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Locale locale,
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(
                value = "X-Analytics-Session",
                required = false
            ) String analyticsSession,
            @RequestHeader(
                value = "X-Analytics-Search",
                required = false
            ) String analyticsSearch) {

        var result = search.find(
                query,
                page,
                size,
                locale.getLanguage());

        analytics.record(
                jwt,
                analyticsSession,
                analyticsSearch,
                query,
                page,
                size,
                result);
        return ResponseEntity.ok().varyBy(HttpHeaders.ACCEPT_LANGUAGE)
                .body(result);
    }
}

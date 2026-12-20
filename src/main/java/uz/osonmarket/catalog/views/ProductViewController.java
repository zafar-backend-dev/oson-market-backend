package uz.osonmarket.catalog.views;

import java.util.UUID;
import java.util.List;
import java.util.Map;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/catalog")
public class ProductViewController {

    private final ProductViewService views;

    public ProductViewController(ProductViewService views) {
        this.views = views;
    }

    @PostMapping("/products/{productId}/views")
    public ResponseEntity<ProductViewService.ViewResult> register(
            @PathVariable UUID productId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ViewInput input) {

        UUID userId = jwt == null
                ? null
                : UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(views.register(
                    productId,
                    userId,
                    input.visitorId()));
    }

    @GetMapping("/products/{productId}/views")
    public ResponseEntity<ProductViewService.ViewResult> count(
            @PathVariable UUID productId) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(views.count(productId));
    }

    @PostMapping("/product-views/batch")
    public ResponseEntity<Map<UUID, Long>> counts(
            @RequestBody BatchInput input) {

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(views.counts(input.productIds()));
    }

    public record ViewInput(UUID visitorId) {}

    public record BatchInput(List<UUID> productIds) {}
}
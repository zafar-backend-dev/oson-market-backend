package uz.osonmarket.catalog.customer.tree;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;
import uz.osonmarket.catalog.media.ProductImageVariants;

@RestController
@RequestMapping("/api/catalog")
public class CatalogTreeController {
    private final CatalogTreeService catalog;
    private final ProductImageVariants variants;

    public CatalogTreeController(CatalogTreeService catalog, ProductImageVariants variants) {
        this.catalog = catalog;
        this.variants = variants;
    }

    @GetMapping("/tree")
    public ResponseEntity<CatalogTree> tree(Locale locale) {
        return ResponseEntity.ok().varyBy(HttpHeaders.ACCEPT_LANGUAGE).body(catalog.tree(locale.getLanguage()));
    }

    @GetMapping("/products/{id}/images/{imageId}")
    public ResponseEntity<byte[]> productImage(@PathVariable UUID id, @PathVariable UUID imageId,
            @RequestParam(defaultValue = "original") String size, WebRequest request) throws IOException {
        int width = switch (size) {
            case "card" -> 480;
            case "detail" -> 960;
            case "detail-large" -> 1440;
            default -> 0;
        };
        UUID mediaId = catalog.productImageMediaId(id, imageId);
        String etag = "\"product-v1-" + mediaId + "-" + width + "\"";
        CacheControl cache = CacheControl.noCache().cachePublic();
        if (request.checkNotModified(etag)) {
            return ResponseEntity.status(304).cacheControl(cache).eTag(etag).build();
        }
        byte[] body = width == 0 ? catalog.productImageContent(mediaId)
                : variants.webp(mediaId, width, () -> catalog.productImageContent(mediaId));
        return ResponseEntity.ok().cacheControl(cache).eTag(etag)
                .contentType(width == 0 ? MediaType.IMAGE_PNG : MediaType.parseMediaType("image/webp"))
                .body(body);
    }

    @GetMapping(value = "/brands/{id}/logo", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> brandLogo(@PathVariable UUID id, WebRequest request) {
        return uz.osonmarket.catalog.media.RevalidatedImage.publicPng(catalog.brandLogo(id), request);
    }
}

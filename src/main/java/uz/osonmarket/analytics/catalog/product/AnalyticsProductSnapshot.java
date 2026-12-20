package uz.osonmarket.analytics.catalog.product;

import java.util.UUID;
import java.time.Instant;
import java.math.BigDecimal;

public record AnalyticsProductSnapshot(
        UUID id,
        UUID sessionId,
        UUID productId,
        String productSlug,
        String productTitleUz,
        String productTitleRu,
        UUID brandId,
        String brandName,
        UUID categoryId,
        String categoryNameUz,
        String categoryNameRu,
        UUID variantId,
        String variantTitleUz,
        String variantTitleRu,
        UUID imageId,
        UUID imageMediaId,
        Integer imagePosition,
        BigDecimal regularPrice,
        BigDecimal salePrice,
        String currencyCode,
        Instant capturedAt) {
}
package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;
import java.math.BigDecimal;

public record AnalyticsTimelineProductResponse(
        UUID snapshotId,
        UUID productId,
        String slug,
        String titleUz,
        String titleRu,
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
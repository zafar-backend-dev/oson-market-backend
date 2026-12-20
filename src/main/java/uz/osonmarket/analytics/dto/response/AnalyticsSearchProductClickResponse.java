package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsSearchProductClickResponse(
        UUID eventId,
        UUID searchId,
        UUID productId,
        UUID snapshotId,
        String productSlug,
        String productTitleUz,
        String productTitleRu,
        Integer resultPosition,
        Instant clickedAt) {
}
package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsCommerceProductResponse(
        UUID productId,
        String slug,
        String titleUz,
        String titleRu,
        long uniqueSubjects,
        long productOpens,
        long favoriteAdds,
        long favoriteRemoves,
        long cartAdds,
        long cartRemoves,
        long quantityChanges,
        long searchResultClicks,
        Instant firstInteractionAt,
        Instant lastInteractionAt) {
}
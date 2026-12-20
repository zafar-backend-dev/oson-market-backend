package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsProductStatisticsResponse(
        UUID productId,
        String slug,
        String titleUz,
        String titleRu,
        String brandName,
        long totalEvents,
        long uniqueSubjects,
        long uniqueSessions,
        long impressions,
        long opens,
        long closes,
        long durationMs,
        long imageViews,
        long imageDurationMs,
        long imageZoomIns,
        long imageZoomOuts,
        long imageSwipes,
        long variantSelections,
        long descriptionViews,
        long priceViews,
        long shares,
        long favoriteAdds,
        long favoriteRemoves,
        long cartAdds,
        long cartRemoves,
        long searchResultClicks,
        Instant firstInteractionAt,
        Instant lastInteractionAt) {
}
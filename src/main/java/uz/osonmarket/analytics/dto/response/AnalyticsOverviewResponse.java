package uz.osonmarket.analytics.dto.response;

import java.time.Instant;

public record AnalyticsOverviewResponse(
        Instant from,
        Instant to,
        long registeredSubjects,
        long analyticsAllowedSubjects,
        long personalizationAllowedSubjects,
        long activeSubjects,
        long totalSessions,
        long webSessions,
        long androidSessions,
        long iosSessions,
        long totalEvents,
        long pageViews,
        long pageRefreshes,
        long productViews,
        long productImageViews,
        long productImageDurationMs,
        long searches,
        long emptySearches,
        long searchResultClicks,
        long favoriteAdds,
        long cartAdds,
        long checkoutStarts,
        long completedOrders,
        long successfulPayments,
        long advertisementViews,
        long advertisementClicks,
        long chatOpens) {
}
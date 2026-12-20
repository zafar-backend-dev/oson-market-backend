package uz.osonmarket.analytics.dto.response;

import java.util.List;
import java.time.Instant;

public record AnalyticsCommerceOverviewResponse(
        Instant from,
        Instant to,
        long productOpens,
        long favoriteAdds,
        long favoriteRemoves,
        long cartOpens,
        long cartAdds,
        long cartRemoves,
        long cartQuantityChanges,
        long cartAbandonments,
        long checkoutStarts,
        long checkoutAbandonments,
        long ordersCreated,
        long ordersCancelled,
        long ordersCompleted,
        long paymentStarts,
        long paymentSuccesses,
        long paymentFailures,
        long paymentCancellations,
        List<AnalyticsCommerceStageResponse> stages) {
}
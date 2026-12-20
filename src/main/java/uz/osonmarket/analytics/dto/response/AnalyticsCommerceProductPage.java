package uz.osonmarket.analytics.dto.response;

import java.util.List;

public record AnalyticsCommerceProductPage(
        List<AnalyticsCommerceProductResponse> products,
        int page,
        int size,
        boolean hasMore) {
}
package uz.osonmarket.analytics.dto.response;

import java.time.Instant;
import java.util.List;

public record AnalyticsAdvertisementAttributionPage(
    List<AnalyticsAdvertisementAttributionResponse> totals,
    List<AnalyticsAdvertisementAttributionResponse> campaigns,
    long verifiedClicks,
    int page,
    int size,
    boolean hasMore,
    boolean schemaAvailable,
    boolean attributionConfigured,
    Instant financialAsOf,
    String attributionModel,
    int attributionWindowHours,
    String reportingBasis,
    AnalyticsAdvertisementConversionResponse conversion
) {}
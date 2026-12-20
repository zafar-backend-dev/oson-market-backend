package uz.osonmarket.analytics.dto.request;

import java.util.UUID;
import java.util.List;

public record AnalyticsBatchRequest(
        UUID sessionId,
        List<AnalyticsEventRequest> events
) {}
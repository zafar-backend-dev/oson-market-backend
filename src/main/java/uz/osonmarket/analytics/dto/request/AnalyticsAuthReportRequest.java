package uz.osonmarket.analytics.dto.request;

import java.time.Instant;

public record AnalyticsAuthReportRequest(
        Instant from,
        Instant to,
        String channel,
        int page,
        int size
) {
}
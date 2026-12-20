package uz.osonmarket.analytics.dto.request;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsCommerceReportRequest(
        Instant from,
        Instant to,
        UUID subjectId,
        UUID productId,
        String channel,
        int page,
        int size) {
}
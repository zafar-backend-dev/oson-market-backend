package uz.osonmarket.analytics.dto.request;

import java.time.Instant;
import java.util.UUID;

public record AnalyticsChatReportRequest(
    Instant from,
    Instant to,
    UUID subjectId,
    UUID productId,
    String channel,
    int page,
    int size
) {
}
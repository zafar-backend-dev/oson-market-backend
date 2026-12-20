package uz.osonmarket.analytics.dto.request;

import java.time.Instant;
import java.util.UUID;

public record AnalyticsCategoryReportRequest(
        Instant from,
        Instant to,
        UUID subjectId,
        UUID categoryId,
        String channel,
        int page,
        int size) {
}
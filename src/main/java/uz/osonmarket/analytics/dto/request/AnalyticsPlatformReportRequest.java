package uz.osonmarket.analytics.dto.request;

import java.time.Instant;
import java.util.UUID;

public record AnalyticsPlatformReportRequest(
        Instant from,
        Instant to,
        UUID subjectId,
        String channel,
        int page,
        int size) {
}
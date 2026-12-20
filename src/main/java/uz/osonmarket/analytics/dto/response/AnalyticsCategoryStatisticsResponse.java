package uz.osonmarket.analytics.dto.response;

import java.time.Instant;
import java.util.UUID;

public record AnalyticsCategoryStatisticsResponse(
        UUID categoryId,
        UUID parentId,
        String slug,
        String nameUz,
        String nameRu,
        Boolean categoryActive,
        long totalEvents,
        long uniqueSubjects,
        long uniqueSessions,
        long opens,
        long durationMs,
        long productImpressions,
        long productOpens,
        long uniqueProducts,
        Instant firstInteractionAt,
        Instant lastInteractionAt) {
}
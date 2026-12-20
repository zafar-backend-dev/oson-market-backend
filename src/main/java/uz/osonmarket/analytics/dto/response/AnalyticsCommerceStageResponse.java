package uz.osonmarket.analytics.dto.response;

public record AnalyticsCommerceStageResponse(
        String eventType,
        String category,
        long eventCount,
        long uniqueSubjects,
        long uniqueSessions) {
}
package uz.osonmarket.analytics.dto.response;

public record AnalyticsEventCountResponse(
        String eventType,
        String category,
        long eventCount,
        long uniqueSubjects) {
}
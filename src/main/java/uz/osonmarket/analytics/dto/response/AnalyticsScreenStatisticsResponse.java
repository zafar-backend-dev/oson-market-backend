package uz.osonmarket.analytics.dto.response;

public record AnalyticsScreenStatisticsResponse(
        String screenCode,
        long totalEvents,
        long uniqueSubjects,
        long uniqueSessions,
        long pageEntries,
        long pageExits,
        long refreshes,
        long buttonClicks,
        long elementDurationMs,
        long uiErrors,
        long apiErrors) {
}
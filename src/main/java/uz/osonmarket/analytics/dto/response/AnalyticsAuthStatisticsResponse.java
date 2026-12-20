package uz.osonmarket.analytics.dto.response;

public record AnalyticsAuthStatisticsResponse(
        String day,
        String channel,
        long uniqueSubjects,
        long uniqueSessions,
        long loginSucceeded,
        long logoutEvents
) {
}
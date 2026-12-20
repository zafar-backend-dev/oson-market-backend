package uz.osonmarket.analytics.dto.response;

public record AnalyticsProfileStatisticsResponse(
        String day,
        String channel,
        long uniqueSubjects,
        long uniqueSessions,
        long profileOpened,
        long profileUpdated,
        long avatarChanged,
        long languageChanged,
        long settingsOpened
) {
}
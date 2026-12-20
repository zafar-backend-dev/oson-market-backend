package uz.osonmarket.analytics.dto.response;

public record AnalyticsPlatformStatisticsResponse(
        String channel,
        long sessions,
        long uniqueSubjects,
        long endedSessions,
        long unclosedSessions,
        long totalEvents,
        long pageEntries,
        long pageExits,
        long pageRefreshes,
        long pullToRefreshes,
        long backNavigations,
        long forwardNavigations,
        long appOpens,
        long appBackgrounds,
        long appResumes,
        long networkDisconnects,
        long networkReconnects,
        long uiErrors,
        long apiErrors) {
}
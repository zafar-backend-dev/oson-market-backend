package uz.osonmarket.analytics.dto.response;

import java.time.Instant;
import java.util.List;

public record AnalyticsNotificationReportPage(
    Summary summary,
    List<ChannelStatistics> channels,
    List<DailyStatistics> daily,
    int page,
    int size,
    boolean hasNext,
    String timezone
) {
    public record Summary(
        long opened,
        long clicked,
        long uniqueSubjects,
        long uniqueSessions,
        double ctr
    ) {}

    public record ChannelStatistics(
        String channel,
        long opened,
        long clicked,
        long uniqueSubjects
    ) {}

    public record DailyStatistics(
        Instant date,
        long opened,
        long clicked,
        long uniqueSubjects
    ) {}
}
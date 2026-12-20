package uz.osonmarket.analytics.dto.request;

import java.time.Instant;

public record AnalyticsNotificationReportRequest(
    Instant from,
    Instant to,
    Integer page,
    Integer size,
    String channel
) {}
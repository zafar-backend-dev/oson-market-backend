package uz.osonmarket.analytics.dto.request;

public record AnalyticsSessionDurationRequest(
        Long activeDurationMs,
        Long idleDurationMs,
        Long backgroundDurationMs,
        Long unknownDurationMs
) {}
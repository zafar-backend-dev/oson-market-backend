package uz.osonmarket.analytics.identity;

import java.util.UUID;

public record AnalyticsSubject(
        UUID id,
        UUID userId
) {}
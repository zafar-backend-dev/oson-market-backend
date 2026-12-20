package uz.osonmarket.analytics.session;

import java.time.Instant;
import java.util.UUID;

import uz.osonmarket.analytics.enums.AnalyticsChannel;
import uz.osonmarket.analytics.enums.AnalyticsLanguage;

public record AnalyticsSession(
        UUID id,
        UUID subjectId,
        AnalyticsChannel channel,
        AnalyticsLanguage language,
        Instant startedAt,
        Instant lastActivityAt,
        Instant endedAt
) {}
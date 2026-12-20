package uz.osonmarket.analytics.dto.response;

import java.util.UUID;
import java.time.Instant;

public record AnalyticsSessionResponse(
        UUID sessionId,
        Instant startedAt
) {}
package uz.osonmarket.analytics.dto.request;

import java.time.Instant;
import java.util.UUID;

public record AnalyticsAdvertisementAttributionRequest(
    Instant from,
    Instant to,
    UUID advertisementId,
    String channel,
    String placement,
    int page,
    int size
) {}
package uz.osonmarket.analytics.dto.response;

import java.time.Instant;

public record AnalyticsConsentResponse(
        boolean analyticsAllowed,
        boolean personalizationAllowed,
        int policyVersion,
        Instant updatedAt
) {}
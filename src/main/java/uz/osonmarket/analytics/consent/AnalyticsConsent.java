package uz.osonmarket.analytics.consent;

import java.time.Instant;
import java.util.UUID;

public record AnalyticsConsent(
        UUID subjectId,
        boolean analyticsAllowed,
        boolean personalizationAllowed,
        int policyVersion,
        Instant updatedAt
) {}
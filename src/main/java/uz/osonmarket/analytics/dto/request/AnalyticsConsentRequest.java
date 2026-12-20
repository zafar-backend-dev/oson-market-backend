package uz.osonmarket.analytics.dto.request;

public record AnalyticsConsentRequest(
        boolean analyticsAllowed,
        boolean personalizationAllowed,
        int policyVersion
) {}
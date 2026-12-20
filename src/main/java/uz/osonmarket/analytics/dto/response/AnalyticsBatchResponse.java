package uz.osonmarket.analytics.dto.response;

public record AnalyticsBatchResponse(
        int received,
        int accepted,
        int duplicates,
        int rejected
) {}